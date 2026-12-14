package io.github.shaoxianshi.gallery.ui.gallery

import org.junit.Assert.assertEquals
import org.junit.Test

class ThumbnailPrefetchTest {
    @Test
    fun windowIsBoundedAndNearestFirst() {
        val targets = prefetchTargets(
            window = PrefetchWindow(first = 50, last = 54, ahead = 4),
            itemCount = 100,
            done = emptySet(),
            inProgress = emptySet(),
            limit = 10,
        )
        // 范围 46..58，距离 50 最近的先取：50,49,51,48,52,47,53,46,54,55
        assertEquals(listOf(50, 49, 51, 48, 52, 47, 53, 46, 54, 55), targets)
    }

    @Test
    fun doneAndInProgressAreSkipped() {
        val targets = prefetchTargets(
            window = PrefetchWindow(first = 10, last = 11, ahead = 2),
            itemCount = 20,
            done = setOf(10, 12),
            inProgress = setOf(9),
        )
        assertEquals(listOf(11, 8, 13), targets)
    }

    @Test
    fun neverReturnsOutOfRangeIndices() {
        assertEquals(
            emptyList<Int>(),
            prefetchTargets(PrefetchWindow(0, 0, 4), 0, emptySet(), emptySet()),
        )
        assertEquals(
            listOf(0, 1, 2),
            prefetchTargets(PrefetchWindow(0, 1, 4), 3, emptySet(), emptySet()),
        )
    }
}

class StaleBatchTest {
    @Test
    fun staleBatchIsDroppedOnceViewportMoves() {
        val old = PrefetchWindow(first = 10, last = 12, ahead = 3)
        val fresh = PrefetchWindow(first = 80, last = 82, ahead = 3)
        assertEquals(true, isStillCurrent(old, old))
        assertEquals(false, isStillCurrent(fresh, old))
        assertEquals(true, isStillCurrent(null, old))
    }
}
