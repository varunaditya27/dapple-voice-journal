package com.varunaditya27.dapple.domain.repository

import com.varunaditya27.dapple.core.time.CaptureTime
import com.varunaditya27.dapple.domain.model.EntryDetail
import com.varunaditya27.dapple.domain.model.EntrySummary
import kotlinx.coroutines.flow.Flow
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

interface EntryRepository {
    fun observeTimeline(): Flow<List<EntrySummary>>
    fun observeRecent(limit: Int): Flow<List<EntrySummary>>
    fun observeTrash(): Flow<List<EntrySummary>>
    fun observeDetail(id: String): Flow<EntryDetail?>
    fun observeDatesWithEntries(month: YearMonth): Flow<Set<LocalDate>>
    fun observeStorage(): Flow<StorageUsage>

    suspend fun setTitle(id: String, title: String)

    /** Saves a user edit as a new revision; the original transcript is never touched. */
    suspend fun addRevision(id: String, text: String)
    suspend fun moveToTrash(id: String)
    suspend fun restore(id: String)
    suspend fun deletePermanently(id: String)
    suspend fun emptyTrash()
}

data class StorageUsage(val entryCount: Int, val audioBytes: Long, val totalBytes: Long)

data class SearchResult(val summary: EntrySummary, val snippet: String?)

interface SearchRepository {
    /** Blank [query] with a date range lists that range; both blank returns nothing. */
    suspend fun search(query: String, from: LocalDate?, to: LocalDate?): List<SearchResult>
}

/** Markers wrapped around matched words in [SearchResult.snippet]. */
const val SNIPPET_OPEN = '\u0001'
const val SNIPPET_CLOSE = '\u0002'

data class Draft(val id: String, val file: File)

/** The recording subsystem's only door into storage. */
interface RecordingStore {
    suspend fun beginDraft(time: CaptureTime): Draft

    /** Finalises the draft's audio and commits the entry. Returns the entry id. */
    suspend fun commit(draftId: String, elapsedMs: Long?, interrupted: Boolean): String
    suspend fun discard(draftId: String)
}

class NothingRecordedException : Exception("The recording contains no usable audio")

data class TranscriptionOutput(val text: String, val engine: String, val model: String)

class ModelMissingException(val model: String) : Exception("The speech model $model is not on this phone")

/** Turns a saved audio file into text. Implementations must run off the main thread. */
interface TranscriptionEngine {
    suspend fun transcribe(audio: File, model: String): TranscriptionOutput
}

interface TranscriptionQueue {
    fun observeFailedCount(): Flow<Int>
    suspend fun retry(entryId: String)
    suspend fun retryAllFailed()
}
