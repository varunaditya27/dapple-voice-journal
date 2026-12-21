package com.varunaditya27.dapple.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.varunaditya27.dapple.data.audio.AudioStorage
import com.varunaditya27.dapple.data.local.AudioAssetEntity
import com.varunaditya27.dapple.data.local.DappleDatabase
import com.varunaditya27.dapple.data.local.EntryEntity
import com.varunaditya27.dapple.data.local.TranscriptionJobEntity
import com.varunaditya27.dapple.data.transcription.TranscriptionCoordinator
import com.varunaditya27.dapple.domain.repository.ModelMissingException
import com.varunaditya27.dapple.domain.repository.TranscriptionEngine
import com.varunaditya27.dapple.domain.repository.TranscriptionOutput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class ScriptedEngine(var behaviour: () -> String) : TranscriptionEngine {
    var calls = 0

    override suspend fun transcribe(audio: File, model: String): TranscriptionOutput {
        calls++
        return TranscriptionOutput(behaviour(), "fake", model)
    }
}

@RunWith(AndroidJUnit4::class)
class TranscriptionCoordinatorTest {
    private lateinit var db: DappleDatabase
    private lateinit var root: File
    private lateinit var engine: ScriptedEngine
    private lateinit var coordinator: TranscriptionCoordinator
    private var retriesScheduled = 0
    private var clock = 1_000L

    @Before fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        root = File(context.cacheDir, "tc-${System.nanoTime()}").also { it.mkdirs() }
        db = DappleDatabase.buildInMemory(context)
        engine = ScriptedEngine { "Um, walked to the market today. Bought plums." }
        coordinator = TranscriptionCoordinator(
            scope = CoroutineScope(Dispatchers.Default),
            database = db,
            storage = AudioStorage(root),
            engine = engine,
            model = { "tiny.en" },
            scheduleRetry = { retriesScheduled++ },
            now = { clock },
        )
    }

    @After fun tearDown() {
        db.close()
        root.deleteRecursively()
    }

    private suspend fun seed(id: String = "e1", title: String? = null, titleEdited: Boolean = false) {
        val dao = db.journalDao()
        dao.insertEntry(EntryEntity(id, title, titleEdited, "SAVED", 1, 1, 1, 2, "UTC", 0, "2026-12-20", "en", null))
        dao.insertAudio(AudioAssetEntity("a$id", id, "archive/audio/2026/12/$id.m4a", "audio/mp4", "aac", 1000, 1, null, "OK"))
        dao.upsertJob(TranscriptionJobEntity(id, "PENDING", 0, null, 1))
    }

    @Test fun successSavesOriginalRevisionTitleAndCompletes() = runBlocking {
        seed()
        assertTrue(coordinator.drain())
        val dao = db.journalDao()
        val revision = dao.revisions("e1").single()
        assertEquals(1, revision.revisionNumber)
        assertTrue(revision.isOriginal)
        assertEquals("fake", revision.engine)
        assertEquals("Walked to the market today", dao.entry("e1")!!.title)
        assertEquals("COMPLETED", dao.job("e1")!!.state)
    }

    @Test fun editedTitleIsNotOverwritten() = runBlocking {
        seed(title = "My own title", titleEdited = true)
        coordinator.drain()
        assertEquals("My own title", db.journalDao().entry("e1")!!.title)
    }

    @Test fun emptyTranscriptCompletesWithoutATitle() = runBlocking {
        engine.behaviour = { "" }
        seed()
        coordinator.drain()
        assertEquals("COMPLETED", db.journalDao().job("e1")!!.state)
        assertNull(db.journalDao().entry("e1")!!.title)
    }

    @Test fun failureWaitsForRetryThenGivesUpAfterThreeAttempts() = runBlocking {
        engine.behaviour = { error("out of memory") }
        seed()
        assertFalse(coordinator.drain())
        assertEquals("RETRY_PENDING", db.journalDao().job("e1")!!.state)
        assertEquals(1, retriesScheduled)
        coordinator.drain()
        assertEquals(1, engine.calls)
        clock += 30_000
        coordinator.drain()
        assertEquals(2, engine.calls)
        clock += 60_000
        coordinator.drain()
        val job = db.journalDao().job("e1")!!
        assertEquals("FAILED", job.state)
        assertEquals(3, job.attempts)
        assertEquals("out of memory", job.lastError)
        assertEquals(3, engine.calls)
    }

    @Test fun missingModelFailsImmediatelyAndKeepsAudio() = runBlocking {
        engine.behaviour = { throw ModelMissingException("tiny.en") }
        seed()
        coordinator.drain()
        assertEquals("FAILED", db.journalDao().job("e1")!!.state)
        assertEquals(1, engine.calls)
        assertEquals(1, db.journalDao().allAudio().size)
    }

    @Test fun retryRequeuesAFailedJobAndItThenSucceeds() = runBlocking {
        engine.behaviour = { throw ModelMissingException("tiny.en") }
        seed()
        coordinator.drain()
        engine.behaviour = { "Back online." }
        db.journalDao().requeueJob("e1", 5)
        coordinator.drain()
        assertEquals("COMPLETED", db.journalDao().job("e1")!!.state)
        assertEquals("Back online.", db.journalDao().revisions("e1").single().text)
    }

    @Test fun interruptedJobsAreRequeuedOnRestart() = runBlocking {
        seed()
        db.journalDao().upsertJob(TranscriptionJobEntity("e1", "PROCESSING", 0, null, 1))
        db.journalDao().requeueInterruptedJobs(2)
        assertEquals("PENDING", db.journalDao().job("e1")!!.state)
    }
}
