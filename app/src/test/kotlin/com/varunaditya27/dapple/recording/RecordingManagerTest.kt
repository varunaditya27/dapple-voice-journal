package com.varunaditya27.dapple.recording

import com.varunaditya27.dapple.core.time.CaptureTime
import com.varunaditya27.dapple.domain.repository.Draft
import com.varunaditya27.dapple.domain.repository.NothingRecordedException
import com.varunaditya27.dapple.domain.repository.RecordingStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

private class FakeRecorder(var failOnStart: Boolean = false) : AudioRecorder {
    var onError: () -> Unit = {}
    var started = false
    var paused = false
    var released = false

    override fun start(file: File, onError: () -> Unit) {
        if (failOnStart) throw IllegalStateException("mic busy")
        this.onError = onError
        started = true
    }

    override fun pause() { paused = true }
    override fun resume() { paused = false }
    override fun level() = 0.5f
    override fun stop() {}
    override fun release() { released = true }
}

private class FakeStore : RecordingStore {
    val discarded = mutableListOf<String>()
    var commits = mutableListOf<Triple<String, Long?, Boolean>>()
    var commitError: Exception? = null
    var drafts = 0

    override suspend fun beginDraft(time: CaptureTime): Draft = Draft("d${++drafts}", File("d$drafts.aac"))

    override suspend fun commit(draftId: String, elapsedMs: Long?, interrupted: Boolean): String {
        commitError?.let { throw it }
        commits += Triple(draftId, elapsedMs, interrupted)
        return draftId
    }

    override suspend fun discard(draftId: String) { discarded += draftId }
}

@OptIn(ExperimentalCoroutinesApi::class)
class RecordingManagerTest {
    private class Rig(scope: TestScope, val recorder: FakeRecorder = FakeRecorder(), var free: Long = Long.MAX_VALUE) {
        val store = FakeStore()
        val manager = RecordingManager(
            scope = scope.backgroundScope,
            newRecorder = { recorder },
            store = store,
            freeBytes = { free },
            monotonicMs = { scope.currentTime },
        )
    }

    @Test fun elapsedTimeExcludesPausedTime() = runTest {
        val rig = Rig(this)
        rig.manager.start()
        advanceTimeBy(2_000); runCurrent()
        rig.manager.pause()
        assertEquals(RecordingState.Paused(2_000), rig.manager.state.value)
        advanceTimeBy(60_000); runCurrent()
        rig.manager.resume()
        advanceTimeBy(3_000); runCurrent()
        rig.manager.stop()
        val saved = rig.manager.state.value
        assertIs<RecordingState.Saved>(saved)
        assertEquals(5_000L, rig.store.commits.single().second)
        assertTrue(rig.recorder.released)
    }

    @Test fun stateReportsLiveLevelWhileRecording() = runTest {
        val rig = Rig(this)
        rig.manager.start()
        advanceTimeBy(500); runCurrent()
        val state = rig.manager.state.value
        assertIs<RecordingState.Recording>(state)
        assertEquals(0.5f, state.level)
    }

    @Test fun lowStorageAtStartFailsWithoutCreatingADraft() = runTest {
        val rig = Rig(this, free = 1_000)
        rig.manager.start()
        assertEquals(RecordingState.Failed(FailureReason.STORAGE_LOW), rig.manager.state.value)
        assertEquals(0, rig.store.drafts)
    }

    @Test fun recorderThatCannotStartDiscardsItsDraft() = runTest {
        val rig = Rig(this, FakeRecorder(failOnStart = true))
        rig.manager.start()
        assertEquals(RecordingState.Failed(FailureReason.RECORDER_ERROR), rig.manager.state.value)
        assertEquals(listOf("d1"), rig.store.discarded)
    }

    @Test fun recorderErrorKeepsTheCapturedAudioAsInterrupted() = runTest {
        val rig = Rig(this)
        rig.manager.start()
        advanceTimeBy(4_000); runCurrent()
        rig.recorder.onError()
        runCurrent()
        assertEquals(RecordingState.Saved("d1", interrupted = true), rig.manager.state.value)
        assertEquals(Triple("d1", 4_000L, true), rig.store.commits.single())
    }

    @Test fun storageRunningOutDuringRecordingSavesWhatExists() = runTest {
        val rig = Rig(this)
        rig.manager.start()
        advanceTimeBy(500); runCurrent()
        rig.free = 1_000
        advanceTimeBy(1_500); runCurrent()
        assertEquals(RecordingState.Saved("d1", interrupted = true), rig.manager.state.value)
    }

    @Test fun discardReturnsToIdleAndRemovesTheDraft() = runTest {
        val rig = Rig(this)
        rig.manager.start()
        advanceTimeBy(1_000); runCurrent()
        rig.manager.discard()
        assertEquals(RecordingState.Idle, rig.manager.state.value)
        assertEquals(listOf("d1"), rig.store.discarded)
        assertTrue(rig.store.commits.isEmpty())
    }

    @Test fun emptyRecordingReportsNothingRecorded() = runTest {
        val rig = Rig(this)
        rig.store.commitError = NothingRecordedException()
        rig.manager.start()
        rig.manager.stop()
        assertEquals(RecordingState.Failed(FailureReason.NOTHING_RECORDED), rig.manager.state.value)
    }

    @Test fun failedSaveKeepsTheDraftForRecovery() = runTest {
        val rig = Rig(this)
        rig.store.commitError = IllegalStateException("disk full")
        rig.manager.start()
        rig.manager.stop()
        assertEquals(RecordingState.Failed(FailureReason.SAVE_FAILED), rig.manager.state.value)
        assertTrue(rig.store.discarded.isEmpty())
    }

    @Test fun secondStartWhileRecordingIsIgnored() = runTest {
        val rig = Rig(this)
        rig.manager.start()
        rig.manager.start()
        assertEquals(1, rig.store.drafts)
    }
}
