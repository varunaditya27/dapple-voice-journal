package com.varunaditya27.dapple.recording

enum class FailureReason { PERMISSION, STORAGE_LOW, RECORDER_ERROR, NOTHING_RECORDED, SAVE_FAILED }

sealed interface RecordingState {
    data object Idle : RecordingState
    data object Preparing : RecordingState
    data class Recording(val elapsedMs: Long, val level: Float) : RecordingState
    data class Paused(val elapsedMs: Long) : RecordingState
    data object Finalising : RecordingState

    /** [interrupted] means the recording stopped early (low storage, recorder error) but the audio was kept. */
    data class Saved(val entryId: String, val interrupted: Boolean) : RecordingState
    data class Failed(val reason: FailureReason) : RecordingState
}

val RecordingState.isActive: Boolean
    get() = this is RecordingState.Preparing || this is RecordingState.Recording ||
        this is RecordingState.Paused || this is RecordingState.Finalising
