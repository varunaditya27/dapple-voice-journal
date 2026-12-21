package com.varunaditya27.dapple.data.repository

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import com.varunaditya27.dapple.core.time.CaptureTime
import com.varunaditya27.dapple.data.audio.AudioFinalizer
import com.varunaditya27.dapple.data.audio.AudioStorage
import com.varunaditya27.dapple.data.local.AudioAssetEntity
import com.varunaditya27.dapple.data.local.DappleDatabase
import com.varunaditya27.dapple.data.local.EntryEntity
import com.varunaditya27.dapple.data.local.EntryEventEntity
import com.varunaditya27.dapple.data.local.RecordingDraftEntity
import com.varunaditya27.dapple.data.local.SCHEMA_VERSION
import com.varunaditya27.dapple.data.local.TranscriptionJobEntity
import com.varunaditya27.dapple.domain.model.EntryStatus
import com.varunaditya27.dapple.domain.model.IntegrityStatus
import com.varunaditya27.dapple.domain.model.TranscriptionState
import com.varunaditya27.dapple.domain.repository.Draft
import com.varunaditya27.dapple.domain.repository.NothingRecordedException
import com.varunaditya27.dapple.domain.repository.RecordingStore
import java.time.LocalDate
import java.util.UUID

class RecordingRepository(
    private val database: DappleDatabase,
    private val storage: AudioStorage,
    private val finalizer: AudioFinalizer,
    private val onCommitted: () -> Unit = {},
    private val now: () -> Long = System::currentTimeMillis,
) : RecordingStore {
    private val dao = database.journalDao()

    override suspend fun beginDraft(time: CaptureTime): Draft {
        val id = UUID.randomUUID().toString()
        val file = storage.tempFile(id)
        dao.upsertDraft(RecordingDraftEntity(id, time.epochMs, time.zoneId, time.utcOffsetSeconds, time.localDate.toString(), file.name))
        return Draft(id, file)
    }

    override suspend fun commit(draftId: String, elapsedMs: Long?, interrupted: Boolean): String {
        val draft = dao.drafts().firstOrNull { it.id == draftId } ?: error("Unknown draft $draftId")
        val temp = storage.tempFile(draftId)
        val date = LocalDate.parse(draft.localDate)
        val relative = storage.relativePath(draftId, date)
        val alreadyMoved = storage.resolve(relative).exists()

        val committedAt = now()
        // A recovered recording ended when its file was last written, not when we found it.
        val endedAt = if (elapsedMs == null) temp.lastModified().takeIf { it > 0 } ?: committedAt else committedAt
        val audio = if (alreadyMoved) {
            val file = storage.resolve(relative)
            file to finalizer.probeDurationMs(file)
        } else {
            val part = storage.remuxTarget(draftId)
            val measured = try {
                finalizer.remux(temp, part)
            } catch (e: NothingRecordedException) {
                discard(draftId)
                throw e
            }
            storage.commit(part, relative) to measured
        }
        val (file, measuredMs) = audio
        val durationMs = elapsedMs ?: measuredMs

        val entry = EntryEntity(
            id = draftId,
            title = null,
            titleEdited = false,
            status = (if (interrupted) EntryStatus.INTERRUPTED else EntryStatus.SAVED).name,
            createdAt = committedAt,
            updatedAt = committedAt,
            recordingStartedAt = draft.startedAt,
            recordingEndedAt = endedAt,
            timezoneId = draft.timezoneId,
            utcOffsetSeconds = draft.utcOffsetSeconds,
            localDate = draft.localDate,
            language = "en",
            deletedAt = null,
        )
        val asset = AudioAssetEntity(
            id = UUID.randomUUID().toString(),
            entryId = draftId,
            relativePath = relative,
            mimeType = "audio/mp4",
            codec = "aac",
            durationMs = durationMs,
            sizeBytes = file.length(),
            sha256 = AudioStorage.sha256(file),
            integrity = IntegrityStatus.OK.name,
        )
        val event = EntryEventEntity(
            UUID.randomUUID().toString(), draftId, if (interrupted) EVENT_INTERRUPTED else EVENT_RECORDED, committedAt, null,
        )
        val job = TranscriptionJobEntity(draftId, TranscriptionState.PENDING.name, 0, null, committedAt)
        database.useWriterConnection {
            it.immediateTransaction {
                dao.insertEntryWithAudio(entry, asset, event, job)
                dao.deleteDraft(draftId)
            }
        }
        temp.delete()
        onCommitted()
        return draftId
    }

    override suspend fun discard(draftId: String) {
        dao.deleteDraft(draftId)
        storage.tempFile(draftId).delete()
        storage.remuxTarget(draftId).delete()
    }

    /** Commits every draft left by a crash. Drafts with no usable audio are dropped. Returns the recovered entry ids. */
    suspend fun recoverDrafts(): List<String> {
        val recovered = mutableListOf<String>()
        for (draft in dao.drafts()) {
            if (dao.entry(draft.id) != null) {
                discard(draft.id)
                continue
            }
            try {
                commit(draft.id, elapsedMs = null, interrupted = true)
                recovered += draft.id
            } catch (e: NothingRecordedException) {
                // Nothing playable was ever written; commit() already removed the draft.
            } catch (e: Exception) {
                // Leave it for the next launch rather than lose it.
            }
        }
        return recovered
    }

    companion object {
        const val EVENT_RECORDED = "RECORDED"
        const val EVENT_INTERRUPTED = "INTERRUPTED"
    }
}
