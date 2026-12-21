package com.varunaditya27.dapple.data.search

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FtsQueryTest {
    @Test fun blankInputGivesNoQuery() {
        assertNull(FtsQuery.build(""))
        assertNull(FtsQuery.build("   "))
        assertNull(FtsQuery.build("\"\""))
    }

    @Test fun wordsAreAndedAndLastIsPrefix() {
        assertEquals("\"morning\" \"walk\"*", FtsQuery.build("morning walk"))
    }

    @Test fun quotedPhraseStaysWholeAndIsNotPrefixed() {
        assertEquals("\"project ideas\" \"next\"*", FtsQuery.build("\"project ideas\" next"))
        assertEquals("\"project ideas\"", FtsQuery.build("\"project ideas\""))
    }

    @Test fun operatorsAreTreatedAsText() {
        assertEquals("\"NEAR\" \"OR\" \"-x\"*", FtsQuery.build("NEAR OR -x"))
    }

    @Test fun unbalancedQuoteDoesNotThrow() {
        assertEquals("\"hello\" \"wor\"*", FtsQuery.build("\"hello wor"))
    }
}
