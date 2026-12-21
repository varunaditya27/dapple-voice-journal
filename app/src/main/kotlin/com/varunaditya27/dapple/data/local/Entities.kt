package com.varunaditya27.dapple.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

const val SCHEMA_VERSION = 1

@Entity(
    tableName = "entries",
    indices = [Index("recordingStartedAt"), Index("localDate"), Index("deletedAt")],
)
data class EntryEntity(
    @PrimaryKey val id: String,
    val title: String?,
    val titleEdited: Boolean,
    val status: String,
    val createdAt: Long,
    val updatedAt: Long,
    val recordingStartedAt: Long,
    val recordingEndedAt: Long?,
    val timezoneId: String,
    val utcOffsetSeconds: Int,
    val localDate: String,
    val language: String,
    val deletedAt: Long?,
    val schemaVersion: Int = SCHEMA_VERSION,
)

@Entity(
    tableName = "audio_assets",
    foreignKeys = [ForeignKey(EntryEntity::class, ["id"], ["entryId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("entryId", unique = true)],
)
data class AudioAssetEntity(
    @PrimaryKey val id: String,
    val entryId: String,
    val relativePath: String,
    val mimeType: String,
    val codec: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val sha256: String?,
    val integrity: String,
)

@Entity(
    tableName = "transcript_revisions",
    foreignKeys = [ForeignKey(EntryEntity::class, ["id"], ["entryId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("entryId", "revisionNumber", unique = true)],
)
data class TranscriptRevisionEntity(
    @PrimaryKey val id: String,
    val entryId: String,
    val revisionNumber: Int,
    val text: String,
    val isOriginal: Boolean,
    val createdAt: Long,
    val engine: String?,
    val model: String?,
)

@Entity(
    tableName = "entry_events",
    foreignKeys = [ForeignKey(EntryEntity::class, ["id"], ["entryId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("entryId")],
)
data class EntryEventEntity(
    @PrimaryKey val id: String,
    val entryId: String,
    val type: String,
    val occurredAt: Long,
    val details: String?,
)

@Entity(
    tableName = "transcription_jobs",
    foreignKeys = [ForeignKey(EntryEntity::class, ["id"], ["entryId"], onDelete = ForeignKey.CASCADE)],
)
data class TranscriptionJobEntity(
    @PrimaryKey val entryId: String,
    val state: String,
    val attempts: Int,
    val lastError: String?,
    val updatedAt: Long,
)

/** Recoverable metadata for a recording that has not been committed as an entry yet. */
@Entity(tableName = "recording_drafts")
data class RecordingDraftEntity(
    @PrimaryKey val id: String,
    val startedAt: Long,
    val timezoneId: String,
    val utcOffsetSeconds: Int,
    val localDate: String,
    val tempFileName: String,
)

data class EntrySummaryRow(
    @androidx.room.Embedded val entry: EntryEntity,
    val durationMs: Long?,
    val transcriptionState: String?,
    val preview: String?,
)
