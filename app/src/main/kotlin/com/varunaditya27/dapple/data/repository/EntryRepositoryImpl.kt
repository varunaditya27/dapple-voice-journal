package com.varunaditya27.dapple.data.repository

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import com.varunaditya27.dapple.data.audio.AudioStorage
import com.varunaditya27.dapple.data.local.DappleDatabase
import com.varunaditya27.dapple.data.local.EntryEventEntity
import com.varunaditya27.dapple.data.local.TranscriptRevisionEntity
import com.varunaditya27.dapple.domain.model.EntryDetail
import com.varunaditya27.dapple.domain.model.EntrySummary
import com.varunaditya27.dapple.domain.model.TranscriptionState
import com.varunaditya27.dapple.domain.repository.EntryRepository
import com.varunaditya27.dapple.domain.repository.StorageUsage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

class EntryRepositoryImpl(
    private val database: DappleDatabase,
    private val storage: AudioStorage,
    private val now: () -> Long = System::currentTimeMillis,
) : EntryRepository {
    private val dao = database.journalDao()

    override fun observeTimeline(): Flow<List<EntrySummary>> = dao.observeTimeline().map { rows -> rows.map { it.toDomain() } }

    override fun observeRecent(limit: Int): Flow<List<EntrySummary>> =
        dao.observeRecent(limit).map { rows -> rows.map { it.toDomain() } }

    override fun observeTrash(): Flow<List<EntrySummary>> = dao.observeTrash().map { rows -> rows.map { it.toDomain() } }

    override fun observeDetail(id: String): Flow<EntryDetail?> = combine(
        dao.observeEntry(id),
        dao.observeAudio(id),
        dao.observeRevisions(id),
        dao.observeJob(id),
    ) { entry, audio, revisions, job ->
        entry?.let {
            EntryDetail(
                entry = it.toDomain(),
                audio = audio?.toDomain(),
                transcriptionState = job?.state?.let(TranscriptionState::valueOf) ?: TranscriptionState.PENDING,
                transcriptionError = job?.lastError,
                revisions = revisions.map { r -> r.toDomain() },
            )
        }
    }

    override fun observeDatesWithEntries(month: YearMonth): Flow<Set<LocalDate>> =
        dao.observeDatesWithEntries(month.atDay(1).toString(), month.plusMonths(1).atDay(1).toString())
            .map { dates -> dates.map(LocalDate::parse).toSet() }

    override fun observeStorage(): Flow<StorageUsage> = combine(dao.observeEntryCount(), dao.observeAudioBytes()) { count, bytes ->
        StorageUsage(count, bytes, storage.usageBytes())
    }

    override suspend fun setTitle(id: String, title: String) {
        val clean = title.trim()
        database.useWriterConnection {
            it.immediateTransaction {
                dao.setTitle(id, clean.ifEmpty { null }, edited = clean.isNotEmpty(), now = now())
                dao.insertEvent(event(id, EVENT_TITLE_EDITED))
            }
        }
    }

    override suspend fun addRevision(id: String, text: String) {
        val at = now()
        database.useWriterConnection {
            it.immediateTransaction {
                dao.insertRevision(
                    TranscriptRevisionEntity(
                        id = UUID.randomUUID().toString(),
                        entryId = id,
                        revisionNumber = dao.latestRevisionNumber(id) + 1,
                        text = text,
                        isOriginal = false,
                        createdAt = at,
                        engine = null,
                        model = null,
                    ),
                )
                dao.touch(id, at)
                dao.insertEvent(event(id, EVENT_TRANSCRIPT_EDITED))
            }
        }
    }

    override suspend fun moveToTrash(id: String) = setDeleted(id, now(), EVENT_TRASHED)

    override suspend fun restore(id: String) = setDeleted(id, null, EVENT_RESTORED)

    override suspend fun deletePermanently(id: String) {
        val path = dao.audio(id)?.relativePath
        dao.deleteEntry(id)
        // Database first: a leftover file is reported by the integrity check, a dangling row would break playback.
        path?.let(storage::delete)
    }

    override suspend fun emptyTrash() = dao.trashedIds().forEach { deletePermanently(it) }

    private suspend fun setDeleted(id: String, deletedAt: Long?, type: String) {
        database.useWriterConnection {
            it.immediateTransaction {
                dao.setDeletedAt(id, deletedAt, now())
                dao.insertEvent(event(id, type))
            }
        }
    }

    private fun event(entryId: String, type: String) = EntryEventEntity(UUID.randomUUID().toString(), entryId, type, now(), null)

    companion object {
        const val EVENT_TITLE_EDITED = "TITLE_EDITED"
        const val EVENT_TRANSCRIPT_EDITED = "TRANSCRIPT_EDITED"
        const val EVENT_TRASHED = "TRASHED"
        const val EVENT_RESTORED = "RESTORED"
    }
}
