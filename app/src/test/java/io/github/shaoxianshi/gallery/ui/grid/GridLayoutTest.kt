package io.github.shaoxianshi.gallery.ui.grid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class GridLayoutTest {
    @Test
    fun photoKeyVariesBySection() {
        val uri = "content://photo/1"
        assertEquals(uri, gridPhotoKey(null, uri))
        assertNotEquals(gridPhotoKey("2025-06 · 苏州", uri), gridPhotoKey("演出", uri))
        assertNotEquals(gridPhotoKey("A", uri), gridPhotoKey(null, uri))
    }

    @Test
    fun gridScrollTargetMapsProgressToVisibleEntry() {
        val entries = listOf("header", "a", "b").map { GridEntry(it, null) }
        val positions = mapOf<Any, GridRect>(
            "header" to GridRect(0f, 10f, 100f, 100f),
            "a" to GridRect(0f, 120f, 100f, 100f),
            "b" to GridRect(0f, 230f, 100f, 100f),
        )
        // contentHeight 340, viewport 200, maxScroll 140。
        assertEquals(
            0 to 0,
            gridScrollTarget(entries, positions, 340f, 200f, 0f),
        )
        assertEquals(
            0 to 60,
            gridScrollTarget(entries, positions, 340f, 200f, 0.5f),
        )
        // 落在行间空隙时向前吸附到下一行，不把上一行算成可见。
        assertEquals(
            1 to 0,
            gridScrollTarget(entries, positions, 340f, 200f, 0.79f),
        )
        assertEquals(
            1 to 20,
            gridScrollTarget(entries, positions, 340f, 200f, 1f),
        )
    }

    @Test
    fun uniformGridScrollTargetMapsRowsAndOffsets() {
        // 10 项 4 列 -> 3 行，每行高 100、间距 10、上下内边距 12，视口 220。
        // contentHeight 344，maxScroll 124。
        assertEquals(
            0 to 0,
            uniformGridScrollTarget(0f, 10, 4, 100f, 10f, 12f, 220f),
        )
        assertEquals(
            0 to 50,
            uniformGridScrollTarget(0.5f, 10, 4, 100f, 10f, 12f, 220f),
        )
        // 视口 124：maxScroll = 220，落在第二行（index 4）内部。
        assertEquals(
            4 to 98,
            uniformGridScrollTarget(1f, 10, 4, 100f, 10f, 12f, 124f),
        )
        // 视口很小、进度到底时在最后一行；10 项 4 列的最后一行从下标 8 开始。
        assertEquals(
            8 to 92,
            uniformGridScrollTarget(1f, 10, 4, 100f, 10f, 12f, 20f),
        )
    }
}
