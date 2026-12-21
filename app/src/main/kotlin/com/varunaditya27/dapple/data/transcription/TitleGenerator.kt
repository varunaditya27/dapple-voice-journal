package com.varunaditya27.dapple.data.transcription

/**
 * Deterministic title: the first sentence with leading filler words removed, cut to a few words.
 * No model is involved, so the same transcript always gives the same title.
 */
object TitleGenerator {
    private val fillers = setOf(
        "um", "uh", "uhm", "er", "ah", "hmm", "like", "okay", "ok", "so", "well", "right", "yeah",
        "hey", "hi", "hello", "alright", "anyway", "basically", "actually",
    )
    private val sentenceBreak = Regex("(?<=[.!?])\\s+|\\n")
    private val whitespace = Regex("\\s+")

    fun generate(text: String, maxWords: Int = 8): String? {
        for (sentence in text.trim().split(sentenceBreak)) {
            val words = sentence.trim().split(whitespace).filter { it.isNotEmpty() }.toMutableList()
            while (words.isNotEmpty() && words.first().lowercase().trim(',', '.', '!', '?', ';', ':') in fillers) {
                words.removeAt(0)
            }
            if (words.isEmpty()) continue
            val title = words.take(maxWords).joinToString(" ").trimEnd(',', ';', ':', '.', '!', '?', '-')
            if (title.isEmpty()) continue
            val capitalised = title.replaceFirstChar { it.uppercase() }
            return if (words.size > maxWords) "$capitalised…" else capitalised
        }
        return null
    }
}
