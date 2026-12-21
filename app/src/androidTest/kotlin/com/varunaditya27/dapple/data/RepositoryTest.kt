package com.varunaditya27.dapple.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.varunaditya27.dapple.data.audio.AudioStorage
import com.varunaditya27.dapple.data.local.AudioAssetEntity
import com.varunaditya27.dapple.data.local.DappleDatabase
import com.varunaditya27.dapple.data.local.EntryEntity
import com.varunaditya27.dapple.data.local.TranscriptRevisionEntity
import com.varunaditya27.dapple.data.repository.EntryRepositoryImpl
import com.varunaditya27.dapple.data.repository.SearchRepositoryImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class RepositoryTest {
    private lateinit var db: DappleDatabase
    private lateinit var root: File
    private lateinit var entries: EntryRepositoryImpl
    private lateinit var search: SearchRepositoryImpl

    @Before fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        root = File(context.cacheDir, "test-${System.nanoTime()}").also { it.mkdirs() }
        db = DappleDatabase.buildInMemory(context)
        entries = EntryRepositoryImpl(db, AudioStorage(root))
        search = SearchRepositoryImpl(db)
    }

    @After fun tearDown() {
        db.close()
        root.deleteRecursively()
    }

    private suspend fun seed(id: String, text: String, date: String = "2026-12-20") {
        val dao = db.journalDao()
        dao.insertEntry(
            EntryEntity(id, null, false, "SAVED", 1, 1, 1_000, 2_000, "Asia/Kolkata", 19800, date, "en", null),
        )
        dao.insertAudio(AudioAssetEntity("a$id", id, "archive/audio/x/$id.m4a", "audio/mp4", "aac", 5_000, 10, null, "OK"))
        dao.insertRevision(TranscriptRevisionEntity("r$id", id, 1, text, true, 1, "whisper.cpp", "tiny.en"))
    }

    @Test fun searchFindsWordsPhrasesAndPrefixes() = runBlocking {
        seed("1", "Walked by the river this morning and felt calm")
        seed("2", "Project ideas and next steps for the app")
        assertEquals(listOf("1"), search.search("river", null, null).map { it.summary.entry.id })
        assertEquals(listOf("2"), search.search("\"next steps\"", null, null).map { it.summary.entry.id })
        assertEquals(listOf("2"), search.search("proj", null, null).map { it.summary.entry.id })
        assertTrue(search.search("NEAR OR -x", null, null).isEmpty())
    }

    @Test fun trashedEntriesLeaveSearchAndTimelineAndComeBack() = runBlocking {
        seed("1", "unique walnut")
        entries.moveToTrash("1")
        assertTrue(search.search("walnut", null, null).isEmpty())
        assertTrue(entries.observeTimeline().first().isEmpty())
        assertEquals(1, entries.observeTrash().first().size)
        entries.restore("1")
        assertEquals(1, search.search("walnut", null, null).size)
    }

    @Test fun editCreatesRevisionAndSearchSeesTheNewText() = runBlocking {
        seed("1", "original words")
        entries.addRevision("1", "edited sentence")
        val detail = entries.observeDetail("1").first()!!
        assertEquals(listOf(1, 2), detail.revisions.map { it.revisionNumber })
        assertEquals("original words", detail.original!!.text)
        assertEquals("edited sentence", detail.current!!.text)
        assertEquals(1, search.search("edited", null, null).size)
        assertTrue(search.search("original", null, null).isEmpty())
    }

    @Test fun titleChangesReachTheIndex() = runBlocking {
        seed("1", "something")
        entries.setTitle("1", "Zanzibar trip")
        assertEquals(1, search.search("zanzibar", null, null).size)
    }

    @Test fun permanentDeleteRemovesRowsIndexAndFile() = runBlocking {
        seed("1", "temporary thought")
        entries.moveToTrash("1")
        entries.deletePermanently("1")
        assertTrue(search.search("temporary", null, null).isEmpty())
        assertTrue(db.journalDao().allEntryIds().isEmpty())
    }

    @Test fun dateFilterAloneListsThatRange() = runBlocking {
        seed("1", "a", "2026-12-01")
        seed("2", "b", "2026-12-20")
        val result = search.search("", LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 31))
        assertEquals(listOf("2"), result.map { it.summary.entry.id })
    }
}
