package com.varunaditya27.dapple.domain.repository

import com.varunaditya27.dapple.domain.model.EntryDetail
import com.varunaditya27.dapple.domain.model.EntrySummary
import kotlinx.coroutines.flow.Flow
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
