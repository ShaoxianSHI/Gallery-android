package io.github.shaoxianshi.gallery.ui.gallery

import android.net.TestUri
import io.github.shaoxianshi.gallery.core.collation.PinyinKey
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import org.junit.Assert.assertEquals
import org.junit.Test

class SortPhotosTest {
    private fun photo(name: String, camera: String? = null, size: Long = 0) = ScannedPhoto(
        uri = TestUri("content://photo/$name"),
        name = name,
        relPath = name,
        folder = "",
        mimeType = "image/jpeg",
        size = size,
        lastModified = 0,
        camera = camera,
        namePinyin = PinyinKey.of(name),
    )

    @Test
    fun nameSortUsesPinyin() {
        val photos = listOf(photo("Zhang.jpg"), photo("Li.jpg"), photo("An.jpg"))
        assertEquals(
            listOf("An.jpg", "Li.jpg", "Zhang.jpg"),
            sortPhotos(photos, PhotoSort.Name, false).map { it.name },
        )
        assertEquals(
            listOf("Zhang.jpg", "Li.jpg", "An.jpg"),
            sortPhotos(photos, PhotoSort.Name, true).map { it.name },
        )
    }

    @Test
    fun numericSortKeepsNameTieBreak() {
        val photos = listOf(photo("b.jpg", size = 10), photo("a.jpg", size = 10), photo("c.jpg", size = 5))
        assertEquals(
            listOf("c.jpg", "a.jpg", "b.jpg"),
            sortPhotos(photos, PhotoSort.Size, false).map { it.name },
        )
        assertEquals(
            listOf("b.jpg", "a.jpg", "c.jpg"),
            sortPhotos(photos, PhotoSort.Size, true).map { it.name },
        )
    }

    @Test
    fun textSortPutsUnknownLast() {
        val photos = listOf(
            photo("b.jpg", camera = null),
            photo("a.jpg", camera = "Canon"),
            photo("c.jpg", camera = "Apple"),
        )
        assertEquals(
            listOf("c.jpg", "a.jpg", "b.jpg"),
            sortPhotos(photos, PhotoSort.Camera, false).map { it.name },
        )
        assertEquals(
            listOf("a.jpg", "c.jpg", "b.jpg"),
            sortPhotos(photos, PhotoSort.Camera, true).map { it.name },
        )
    }
}
