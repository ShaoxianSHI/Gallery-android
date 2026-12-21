package io.github.shaoxianshi.gallery.core.data.events

import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class EventOrderingTest {
    @Test
    fun eventsAreOrderedNewestFirstWithDatesFallingBackAndUndatedLast() {
        val events = listOf(
            EventEntity(id = 1, name = "旧旅行", startedOn = "2024-05-01"),
            EventEntity(id = 2, name = "无日期乙"),
            EventEntity(id = 3, name = "新旅行", startedOn = "2026-10-01", endedOn = "2026-10-07"),
            EventEntity(id = 4, name = "仅结束日期", endedOn = "2025-08-01"),
            EventEntity(id = 5, name = "无日期甲"),
            EventEntity(id = 6, name = "同日新", startedOn = "2025-01-01", desktopId = 20),
            EventEntity(id = 7, name = "同日旧", startedOn = "2025-01-01", desktopId = 10),
        )

        val ordered = eventsNewestFirst(events)

        assertEquals(
            listOf("新旅行", "仅结束日期", "同日新", "同日旧", "旧旅行", "无日期甲", "无日期乙"),
            ordered.map { it.name },
        )
    }
}
