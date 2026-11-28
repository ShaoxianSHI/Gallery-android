package io.github.shaoxianshi.gallery.core.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DateGroupingTest {
    private val date = LocalDate.of(2024, 5, 3)

    @Test
    fun keyFollowsSelectedGranularity() {
        assertEquals("2024", date.toDateGroupKey(DateGrouping.Year))
        assertEquals("2024-05", date.toDateGroupKey(DateGrouping.Month))
        assertEquals("2024-05-03", date.toDateGroupKey(DateGrouping.Day))
    }

    @Test
    fun keyMatchesOnlyItsOwnRange() {
        assertTrue(dateGroupKeyMatches(date, "2024"))
        assertTrue(dateGroupKeyMatches(date, "2024-05"))
        assertTrue(dateGroupKeyMatches(date, "2024-05-03"))

        assertFalse(dateGroupKeyMatches(date, "2023"))
        assertFalse(dateGroupKeyMatches(date, "2024-04"))
        assertFalse(dateGroupKeyMatches(date, "2024-05-04"))
        assertFalse(dateGroupKeyMatches(date, "broken"))
    }
}
