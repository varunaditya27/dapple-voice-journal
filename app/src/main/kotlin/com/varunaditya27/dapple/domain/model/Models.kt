package com.varunaditya27.dapple.domain.model

import java.time.LocalDate

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class EntryStatus { SAVED, INTERRUPTED }

enum class TranscriptionState { PENDING, PROCESSING, COMPLETED, FAILED, RETRY_PENDING }

enum class IntegrityStatus { OK, MISSING, CHECKSUM_MISMATCH }

data class JournalEntry(
    val id: String,
    val title: String?,
    val titleEdited: Boolean,
    val status: EntryStatus,
    val createdAt: Long,
    val updatedAt: Long,
    val recordingStartedAt: Long,
    val recordingEndedAt: Long?,
    val timezoneId: String,
    val utcOffsetSeconds: Int,
    val localDate: LocalDate,
    val language: String,
    val deletedAt: Long?,
)

data class AudioAsset(
    val id: String,
    val entryId: String,
    val relativePath: String,
    val mimeType: String,
    val codec: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val sha256: String?,
    val integrity: IntegrityStatus,
)

data class TranscriptRevision(
    val id: String,
    val entryId: String,
    val revisionNumber: Int,
    val text: String,
    val isOriginal: Boolean,
    val createdAt: Long,
    val engine: String?,
    val model: String?,
)

data class EntrySummary(
    val entry: JournalEntry,
    val durationMs: Long,
    val transcriptionState: TranscriptionState,
    val preview: String?,
)

data class EntryDetail(
    val entry: JournalEntry,
    val audio: AudioAsset?,
    val transcriptionState: TranscriptionState,
    val transcriptionError: String?,
    val revisions: List<TranscriptRevision>,
) {
    val current: TranscriptRevision? get() = revisions.maxByOrNull { it.revisionNumber }
    val original: TranscriptRevision? get() = revisions.firstOrNull { it.isOriginal }
}
