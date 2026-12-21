package com.varunaditya27.dapple.recording

import com.varunaditya27.dapple.core.time.CaptureTime
import com.varunaditya27.dapple.domain.repository.Draft
import com.varunaditya27.dapple.domain.repository.NothingRecordedException
import com.varunaditya27.dapple.domain.repository.RecordingStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The single owner of a recording. The in-app button, the notification and the widget all go
 * through this class. Elapsed time comes from [monotonicMs], never from wall-clock subtraction.
 */
class RecordingManager(
    private val scope: CoroutineScope,
    private val newRecorder: () -> AudioRecorder,
    private val store: RecordingStore,
    private val freeBytes: () -> Long,
    private val monotonicMs: () -> Long,
    private val captureTime: () -> CaptureTime = { CaptureTime.now() },
) {
    private val _state = MutableStateFlow<RecordingState>(RecordingState.Idle)
    val state: StateFlow<RecordingState> = _state.asStateFlow()

    private val lock = Mutex()
    private var recorder: AudioRecorder? = null
    private var draft: Draft? = null
    private var accumulatedMs = 0L
    private var segmentStartMs = 0L
    private var running = false
    private var ticker: Job? = null

    private fun elapsedMs() = accumulatedMs + if (running) monotonicMs() - segmentStartMs else 0L

    suspend fun start(): Unit = lock.withLock {
        if (_state.value.isActive) return
        _state.value = RecordingState.Preparing
        if (freeBytes() < MIN_START_BYTES) return fail(FailureReason.STORAGE_LOW)
        val newDraft = try {
            store.beginDraft(captureTime())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return fail(FailureReason.SAVE_FAILED)
        }
        val r = newRecorder()
        try {
            r.start(newDraft.file) { scope.launch { onRecorderError() } }
        } catch (e: Exception) {
            r.release()
            store.discard(newDraft.id)
            return fail(FailureReason.RECORDER_ERROR)
        }
        draft = newDraft
        recorder = r
        accumulatedMs = 0L
        segmentStartMs = monotonicMs()
        running = true
        startTicker()
    }

    suspend fun pause(): Unit = lock.withLock {
        val r = recorder ?: return
        if (!running) return
        ticker?.cancel()
        accumulatedMs = elapsedMs()
        running = false
        try {
            r.pause()
            _state.value = RecordingState.Paused(accumulatedMs)
        } catch (e: RuntimeException) {
            finish(interrupted = true)
        }
    }

    suspend fun resume(): Unit = lock.withLock {
        val r = recorder ?: return
        if (running) return
        try {
            r.resume()
        } catch (e: RuntimeException) {
            return finish(interrupted = true)
        }
        segmentStartMs = monotonicMs()
        running = true
        startTicker()
    }

    suspend fun stop(): Unit = lock.withLock { finish(interrupted = false) }

    /** Drops the recording. The caller is responsible for asking the user first. */
    suspend fun discard(): Unit = lock.withLock {
        val d = draft ?: return
        ticker?.cancel()
        running = false
        recorder?.let { runCatching { it.stop() }; it.release() }
        recorder = null
        draft = null
        store.discard(d.id)
        _state.value = RecordingState.Idle
    }

    /** Clears a finished or failed state so the next recording starts from Idle. */
    fun acknowledge() {
        if (_state.value is RecordingState.Saved || _state.value is RecordingState.Failed) {
            _state.value = RecordingState.Idle
        }
    }

    private suspend fun onRecorderError(): Unit = lock.withLock {
        if (recorder != null) finish(interrupted = true)
    }

    private suspend fun interrupt(): Unit = lock.withLock {
        if (recorder != null) finish(interrupted = true)
    }

    private fun startTicker() {
        ticker?.cancel()
        val r = recorder ?: return
        ticker = scope.launch {
            var ticks = 0
            while (isActive) {
                delay(TICK_MS)
                _state.value = RecordingState.Recording(elapsedMs(), r.level())
                if (++ticks % LOW_SPACE_CHECK_TICKS == 0 && freeBytes() < MIN_FREE_BYTES) {
                    launch { interrupt() }
                }
            }
        }
        _state.value = RecordingState.Recording(elapsedMs(), 0f)
    }

    /** Callers hold [lock]. */
    private suspend fun finish(interrupted: Boolean) {
        val r = recorder ?: return
        val d = draft ?: return
        ticker?.cancel()
        val elapsed = elapsedMs()
        running = false
        _state.value = RecordingState.Finalising
        runCatching { r.stop() }
        r.release()
        recorder = null
        draft = null
        try {
            _state.value = RecordingState.Saved(store.commit(d.id, elapsed, interrupted), interrupted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: NothingRecordedException) {
            _state.value = RecordingState.Failed(FailureReason.NOTHING_RECORDED)
        } catch (e: Exception) {
            // The draft and its temp file stay on disk; recovery retries the commit on next launch.
            _state.value = RecordingState.Failed(FailureReason.SAVE_FAILED)
        }
    }

    private fun fail(reason: FailureReason) {
        _state.value = RecordingState.Failed(reason)
    }

    companion object {
        const val TICK_MS = 50L
        private const val LOW_SPACE_CHECK_TICKS = 20
        const val MIN_START_BYTES = 50L * 1024 * 1024
        const val MIN_FREE_BYTES = 10L * 1024 * 1024
    }
}
