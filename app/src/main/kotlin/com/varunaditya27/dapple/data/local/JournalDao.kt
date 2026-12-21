package com.varunaditya27.dapple.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

private const val SUMMARY_SELECT = """
    SELECT e.*, a.durationMs AS durationMs, j.state AS transcriptionState,
      (SELECT substr(r.text, 1, 160) FROM transcript_revisions r
        WHERE r.entryId = e.id ORDER BY r.revisionNumber DESC LIMIT 1) AS preview
    FROM entries e
    LEFT JOIN audio_assets a ON a.entryId = e.id
    LEFT JOIN transcription_jobs j ON j.entryId = e.id
"""

@Dao
interface JournalDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertEntry(entry: EntryEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAudio(audio: AudioAssetEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRevision(revision: TranscriptRevisionEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertEvent(event: EntryEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJob(job: TranscriptionJobEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDraft(draft: RecordingDraftEntity)

    @Query("DELETE FROM recording_drafts WHERE id = :id")
    suspend fun deleteDraft(id: String)

    @Query("SELECT * FROM recording_drafts")
    suspend fun drafts(): List<RecordingDraftEntity>

    @Query("SELECT * FROM entries WHERE id = :id")
    suspend fun entry(id: String): EntryEntity?

    @Query("SELECT * FROM entries WHERE id = :id")
    fun observeEntry(id: String): Flow<EntryEntity?>

    @Query("SELECT * FROM audio_assets WHERE entryId = :entryId")
    suspend fun audio(entryId: String): AudioAssetEntity?

    @Query("SELECT * FROM audio_assets WHERE entryId = :entryId")
    fun observeAudio(entryId: String): Flow<AudioAssetEntity?>

    @Query("SELECT * FROM audio_assets")
    suspend fun allAudio(): List<AudioAssetEntity>

    @Query("SELECT * FROM transcript_revisions WHERE entryId = :entryId ORDER BY revisionNumber")
    fun observeRevisions(entryId: String): Flow<List<TranscriptRevisionEntity>>

    @Query("SELECT * FROM transcript_revisions WHERE entryId = :entryId ORDER BY revisionNumber")
    suspend fun revisions(entryId: String): List<TranscriptRevisionEntity>

    @Query("SELECT COALESCE(MAX(revisionNumber), 0) FROM transcript_revisions WHERE entryId = :entryId")
    suspend fun latestRevisionNumber(entryId: String): Int

    @Query("SELECT * FROM entry_events WHERE entryId = :entryId ORDER BY occurredAt")
    suspend fun events(entryId: String): List<EntryEventEntity>

    @Query("SELECT * FROM transcription_jobs WHERE entryId = :entryId")
    suspend fun job(entryId: String): TranscriptionJobEntity?

    @Query("SELECT * FROM transcription_jobs WHERE entryId = :entryId")
    fun observeJob(entryId: String): Flow<TranscriptionJobEntity?>

    @Query("SELECT * FROM transcription_jobs WHERE state IN ('PENDING', 'PROCESSING', 'RETRY_PENDING') ORDER BY updatedAt")
    suspend fun unfinishedJobs(): List<TranscriptionJobEntity>

    /** A RETRY_PENDING job keeps its "not before" time in updatedAt, so a failed job waits out its delay. */
    @Query("SELECT * FROM transcription_jobs WHERE state = 'PENDING' OR (state = 'RETRY_PENDING' AND updatedAt <= :now) ORDER BY updatedAt LIMIT 1")
    suspend fun nextRunnableJob(now: Long): TranscriptionJobEntity?

    @Query("SELECT COUNT(*) FROM transcription_jobs WHERE state = 'FAILED'")
    fun observeFailedJobCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM transcription_jobs WHERE state = 'RETRY_PENDING'")
    suspend fun retryPendingCount(): Int

    @Query("UPDATE transcription_jobs SET state = 'RETRY_PENDING', attempts = 0, updatedAt = :now WHERE entryId = :entryId")
    suspend fun requeueJob(entryId: String, now: Long)

    @Query("UPDATE transcription_jobs SET state = 'PENDING', updatedAt = :now WHERE state = 'PROCESSING'")
    suspend fun requeueInterruptedJobs(now: Long)

    @Query("UPDATE transcription_jobs SET state = 'RETRY_PENDING', attempts = 0, updatedAt = :now WHERE state = 'FAILED'")
    suspend fun retryAllFailedJobs(now: Long)

    @Query("$SUMMARY_SELECT WHERE e.deletedAt IS NULL ORDER BY e.recordingStartedAt DESC")
    fun observeTimeline(): Flow<List<EntrySummaryRow>>

    @Query("$SUMMARY_SELECT WHERE e.deletedAt IS NULL ORDER BY e.recordingStartedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<EntrySummaryRow>>

    @Query("$SUMMARY_SELECT WHERE e.deletedAt IS NOT NULL ORDER BY e.deletedAt DESC")
    fun observeTrash(): Flow<List<EntrySummaryRow>>

    @Query("$SUMMARY_SELECT WHERE e.id IN (:ids) AND e.deletedAt IS NULL ORDER BY e.recordingStartedAt DESC")
    suspend fun summaries(ids: List<String>): List<EntrySummaryRow>

    @Query("SELECT DISTINCT localDate FROM entries WHERE deletedAt IS NULL AND localDate >= :from AND localDate < :to")
    fun observeDatesWithEntries(from: String, to: String): Flow<List<String>>

    @Query("SELECT id FROM entries WHERE deletedAt IS NULL AND localDate >= :from AND localDate <= :to ORDER BY recordingStartedAt DESC LIMIT 100")
    suspend fun entryIdsBetween(from: String, to: String): List<String>

    @Query("SELECT id FROM entries")
    suspend fun allEntryIds(): List<String>

    @Query("SELECT * FROM entries ORDER BY recordingStartedAt")
    suspend fun allEntries(): List<EntryEntity>

    @Query("UPDATE entries SET title = :title, titleEdited = :edited, updatedAt = :now WHERE id = :id")
    suspend fun setTitle(id: String, title: String?, edited: Boolean, now: Long)

    @Query("UPDATE entries SET updatedAt = :now WHERE id = :id")
    suspend fun touch(id: String, now: Long)

    @Query("UPDATE entries SET deletedAt = :deletedAt, updatedAt = :now WHERE id = :id")
    suspend fun setDeletedAt(id: String, deletedAt: Long?, now: Long)

    @Query("UPDATE audio_assets SET integrity = :integrity WHERE id = :id")
    suspend fun setIntegrity(id: String, integrity: String)

    @Query("DELETE FROM entries WHERE id = :id")
    suspend fun deleteEntry(id: String)

    @Query("SELECT id FROM entries WHERE deletedAt IS NOT NULL")
    suspend fun trashedIds(): List<String>

    @Query("SELECT COALESCE(SUM(sizeBytes), 0) FROM audio_assets")
    fun observeAudioBytes(): Flow<Long>

    @Query("SELECT COUNT(*) FROM entries WHERE deletedAt IS NULL")
    fun observeEntryCount(): Flow<Int>

    @Transaction
    suspend fun insertEntryWithAudio(entry: EntryEntity, audio: AudioAssetEntity, event: EntryEventEntity, job: TranscriptionJobEntity) {
        insertEntry(entry)
        insertAudio(audio)
        insertEvent(event)
        upsertJob(job)
    }
}
