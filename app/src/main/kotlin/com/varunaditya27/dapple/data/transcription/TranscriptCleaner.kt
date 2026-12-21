package com.varunaditya27.dapple.data.transcription

/** Removes the non-speech tags Whisper writes into transcripts, such as [BLANK_AUDIO] and (music). */
object TranscriptCleaner {
    private val squareTag = Regex("\\[[^\\]]*]")
    private val soundTag = Regex("\\((?:[a-z ]*music|applause|laughter|silence|noise|inaudible)\\)", RegexOption.IGNORE_CASE)
    private val spaces = Regex("\\s+")

    fun clean(raw: String): String = raw.replace(squareTag, " ").replace(soundTag, " ").replace(spaces, " ").trim()
}
