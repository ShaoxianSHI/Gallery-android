package io.github.shaoxianshi.gallery.ui.gallery

import org.junit.Assert.assertEquals
import org.junit.Test

class ThumbnailPrefetchTest {
    @Test
    fun windowIsBoundedAndNearestFirstAndSkipsVisible() {
        val targets = prefetchTargets(
            window = PrefetchWindow(first = 50, last = 54, ahead = 4),
            itemCount = 100,
            done = emptySet(),
            inProgress = emptySet(),
            limit = 10,
        )
        // 范围 46..58，可见的 50..54 由格子自己加载；其余按距可见范围由近到远：
        // 距离 1 的 49/55，距离 2 的 48/56，依此类推。
        assertEquals(listOf(49, 55, 48, 56, 47, 57, 46, 58), targets)
    }

    @Test
    fun doneAndInProgressAreSkipped() {
        val targets = prefetchTargets(
            window = PrefetchWindow(first = 10, last = 11, ahead = 2),
            itemCount = 20,
            done = setOf(10, 12),
            inProgress = setOf(9),
        )
        // 可见 10..11 不取，12 已完成，9 在途，只剩 8 与 13。
        assertEquals(listOf(8, 13), targets)
    }

    @Test
    fun neverReturnsOutOfRangeIndices() {
        assertEquals(
            emptyList<Int>(),
            prefetchTargets(PrefetchWindow(0, 0, 4), 0, emptySet(), emptySet()),
        )
        assertEquals(
            listOf(1, 2),
            prefetchTargets(PrefetchWindow(0, 0, 4), 3, emptySet(), emptySet()),
        )
    }

    @Test
    fun limitKeepsNearestTargetsOnly() {
        assertEquals(
            listOf(9, 11),
            prefetchTargets(PrefetchWindow(10, 10, 4), 100, emptySet(), emptySet(), limit = 2),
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
