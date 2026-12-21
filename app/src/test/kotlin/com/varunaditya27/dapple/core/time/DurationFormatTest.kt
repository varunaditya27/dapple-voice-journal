package com.varunaditya27.dapple.core.time

import kotlin.test.Test
import kotlin.test.assertEquals

class DurationFormatTest {
    @Test fun formatsMinutesAndSeconds() {
        assertEquals("00:00", formatDuration(0))
        assertEquals("00:59", formatDuration(59_999))
        assertEquals("02:34", formatDuration(154_000))
    }

    @Test fun addsHoursFromOneHour() {
        assertEquals("1:00:00", formatDuration(3_600_000))
        assertEquals("1:02:34", formatDuration(3_754_000))
    }

    @Test fun clampsNegative() {
        assertEquals("00:00", formatDuration(-5))
    }
}
