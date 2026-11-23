package io.github.shaoxianshi.gallery.core.data.saf

import org.junit.Assert.assertEquals
import org.junit.Test

class ThumbnailStoreTest {
    @Test
    fun edgeForCell_bucketsByDisplayedPixels() {
        assertEquals(256, ThumbnailStore.edgeForCell(172))
        assertEquals(256, ThumbnailStore.edgeForCell(260))
        assertEquals(256, ThumbnailStore.edgeForCell(272))
        assertEquals(384, ThumbnailStore.edgeForCell(273))
        assertEquals(384, ThumbnailStore.edgeForCell(349))
        assertEquals(384, ThumbnailStore.edgeForCell(400))
        assertEquals(512, ThumbnailStore.edgeForCell(401))
        assertEquals(512, ThumbnailStore.edgeForCell(540))
    }
}
