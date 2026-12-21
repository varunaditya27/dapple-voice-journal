package com.varunaditya27.dapple.data.repository

import androidx.room.useReaderConnection
import com.varunaditya27.dapple.data.local.DappleDatabase
import com.varunaditya27.dapple.data.search.FtsQuery
import com.varunaditya27.dapple.domain.repository.SNIPPET_CLOSE
import com.varunaditya27.dapple.domain.repository.SNIPPET_OPEN
import com.varunaditya27.dapple.domain.repository.SearchRepository
import com.varunaditya27.dapple.domain.repository.SearchResult
import java.time.LocalDate

class SearchRepositoryImpl(private val database: DappleDatabase) : SearchRepository {
    private val dao = database.journalDao()

    override suspend fun search(query: String, from: LocalDate?, to: LocalDate?): List<SearchResult> {
        val match = FtsQuery.build(query)
        if (match == null && from == null && to == null) return emptyList()
        val low = (from ?: LocalDate.of(1970, 1, 1)).toString()
        val high = (to ?: LocalDate.of(9999, 12, 31)).toString()

        val snippets = LinkedHashMap<String, String?>()
        if (match != null) {
            database.useReaderConnection { connection ->
                connection.usePrepared(MATCH_SQL) { stmt ->
                    stmt.bindText(1, "$SNIPPET_OPEN")
                    stmt.bindText(2, "$SNIPPET_CLOSE")
                    stmt.bindText(3, match)
                    stmt.bindText(4, low)
                    stmt.bindText(5, high)
                    while (stmt.step()) snippets[stmt.getText(0)] = stmt.getText(1)
                }
            }
        } else {
            dao.entryIdsBetween(low, high).forEach { snippets[it] = null }
        }
        val rows = dao.summaries(snippets.keys.toList()).associateBy { it.entry.id }
        return snippets.mapNotNull { (id, snippet) -> rows[id]?.let { SearchResult(it.toDomain(), snippet) } }
    }

    private companion object {
        const val MATCH_SQL = """
            SELECT entry_fts.entry_id, snippet(entry_fts, -1, ?, ?, '…', 14)
            FROM entry_fts JOIN entries e ON e.id = entry_fts.entry_id
            WHERE entry_fts MATCH ? AND e.deletedAt IS NULL AND e.localDate >= ? AND e.localDate <= ?
            ORDER BY rank LIMIT 100
        """
    }
}
