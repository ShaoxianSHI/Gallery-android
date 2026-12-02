package io.github.shaoxianshi.gallery.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class DurationTextTest {
    @Test
    fun formatsMinutesAndHoursConsistently() {
        assertEquals("0:00", formatDurationMs(-1))
        assertEquals("0:05", formatDurationMs(5_000))
        assertEquals("1:05", formatDurationMs(65_000))
        assertEquals("1:01:01", formatDurationMs(3_661_000))
    }
}
