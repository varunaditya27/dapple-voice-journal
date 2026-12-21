package com.varunaditya27.dapple.data.search

/**
 * Turns what the user typed into a safe FTS5 MATCH expression.
 * Words are AND-ed, "quoted text" stays a phrase, and the last bare word matches as a prefix
 * so results appear while typing. Everything is quoted, so FTS5 operators typed by the user
 * (NEAR, OR, -, *, :) are plain text instead of a syntax error.
 */
object FtsQuery {
    private val token = Regex("\"([^\"]*)\"|(\\S+)")

    private data class Term(val text: String, val isBareWord: Boolean)

    fun build(input: String): String? {
        val terms = token.findAll(input).mapNotNull { m ->
            val phrase = m.groups[1]?.value?.trim()
            val word = m.groups[2]?.value?.trim('"')
            when {
                phrase != null -> phrase.takeIf { it.isNotEmpty() }?.let { Term(it, isBareWord = false) }
                !word.isNullOrEmpty() -> Term(word, isBareWord = true)
                else -> null
            }
        }.toList()
        if (terms.isEmpty()) return null
        return terms.mapIndexed { i, term ->
            val quoted = "\"" + term.text.replace("\"", "\"\"") + "\""
            if (term.isBareWord && i == terms.lastIndex) "$quoted*" else quoted
        }.joinToString(" ")
    }
}
