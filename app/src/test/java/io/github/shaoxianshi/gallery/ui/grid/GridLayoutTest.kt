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
}
