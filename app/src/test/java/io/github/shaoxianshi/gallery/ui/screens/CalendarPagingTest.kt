package io.github.shaoxianshi.gallery.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class CalendarPagingTest {
    @Test
    fun monthPageRoundTripsAndMovesOneMonthPerPage() {
        val month = YearMonth.of(2026, 11)
        val page = pageOfMonth(month)

        assertEquals(month, monthAtPage(page))
        assertEquals(month.plusMonths(1), monthAtPage(page + 1))
        assertEquals(month.minusMonths(1), monthAtPage(page - 1))
    }

    @Test
    fun weekPageRoundTripsAndMovesOneWeekPerPage() {
        val start = LocalDate.of(2026, 11, 22)
        val page = pageOfWeekStart(start)

        assertEquals(start, weekStartAtPage(page))
        assertEquals(start.plusWeeks(1), weekStartAtPage(page + 1))
        assertEquals(start.minusWeeks(1), weekStartAtPage(page - 1))
    }

    @Test
    fun weekStartsOnSunday() {
        val start = currentWeekStart(LocalDate.of(2026, 11, 28))

        assertEquals(DayOfWeek.SUNDAY, start.dayOfWeek)
        assertEquals(LocalDate.of(2026, 11, 22), start)
        assertTrue(!start.isAfter(LocalDate.of(2026, 11, 28)))
    }
}
