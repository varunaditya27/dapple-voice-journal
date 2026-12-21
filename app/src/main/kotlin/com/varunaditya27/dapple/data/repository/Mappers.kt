package com.varunaditya27.dapple.data.repository

import com.varunaditya27.dapple.data.local.AudioAssetEntity
import com.varunaditya27.dapple.data.local.EntryEntity
import com.varunaditya27.dapple.data.local.EntrySummaryRow
import com.varunaditya27.dapple.data.local.TranscriptRevisionEntity
import com.varunaditya27.dapple.domain.model.AudioAsset
import com.varunaditya27.dapple.domain.model.EntryStatus
import com.varunaditya27.dapple.domain.model.EntrySummary
import com.varunaditya27.dapple.domain.model.IntegrityStatus
import com.varunaditya27.dapple.domain.model.JournalEntry
import com.varunaditya27.dapple.domain.model.TranscriptRevision
import com.varunaditya27.dapple.domain.model.TranscriptionState
import java.time.LocalDate

internal fun EntryEntity.toDomain() = JournalEntry(
    id = id,
    title = title,
    titleEdited = titleEdited,
    status = EntryStatus.valueOf(status),
    createdAt = createdAt,
    updatedAt = updatedAt,
    recordingStartedAt = recordingStartedAt,
    recordingEndedAt = recordingEndedAt,
    timezoneId = timezoneId,
    utcOffsetSeconds = utcOffsetSeconds,
    localDate = LocalDate.parse(localDate),
    language = language,
    deletedAt = deletedAt,
)

internal fun AudioAssetEntity.toDomain() = AudioAsset(
    id = id,
    entryId = entryId,
    relativePath = relativePath,
    mimeType = mimeType,
    codec = codec,
    durationMs = durationMs,
    sizeBytes = sizeBytes,
    sha256 = sha256,
    integrity = IntegrityStatus.valueOf(integrity),
)

internal fun TranscriptRevisionEntity.toDomain() = TranscriptRevision(
    id = id,
    entryId = entryId,
    revisionNumber = revisionNumber,
    text = text,
    isOriginal = isOriginal,
    createdAt = createdAt,
    engine = engine,
    model = model,
)

internal fun EntrySummaryRow.toDomain() = EntrySummary(
    entry = entry.toDomain(),
    durationMs = durationMs ?: 0L,
    transcriptionState = transcriptionState?.let { TranscriptionState.valueOf(it) } ?: TranscriptionState.PENDING,
    preview = preview,
)
