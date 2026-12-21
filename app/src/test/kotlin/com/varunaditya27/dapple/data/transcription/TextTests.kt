package com.varunaditya27.dapple.data.transcription

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TitleGeneratorTest {
    @Test fun usesFirstSentence() {
        assertEquals("Walked by the river this morning", TitleGenerator.generate("Walked by the river this morning. It was calm."))
    }

    @Test fun dropsLeadingFillers() {
        assertEquals("Project ideas for next week", TitleGenerator.generate("Um, okay so project ideas for next week."))
    }

    @Test fun truncatesLongSentencesWithEllipsis() {
        assertEquals("One two three four five six seven eight…", TitleGenerator.generate("one two three four five six seven eight nine ten"))
    }

    @Test fun skipsSentencesThatAreOnlyFiller() {
        assertEquals("Called mom", TitleGenerator.generate("Okay. Called mom."))
    }

    @Test fun emptyOrFillerOnlyGivesNull() {
        assertNull(TitleGenerator.generate(""))
        assertNull(TitleGenerator.generate("Um. Uh."))
    }
}

class TranscriptCleanerTest {
    @Test fun removesWhisperTags() {
        assertEquals("Hello there", TranscriptCleaner.clean(" [BLANK_AUDIO] Hello  there (music) "))
        assertEquals("", TranscriptCleaner.clean("[ Silence ]"))
    }

    @Test fun keepsOrdinaryParentheses() {
        assertEquals("I went (finally) home", TranscriptCleaner.clean("I went (finally) home"))
    }
}
