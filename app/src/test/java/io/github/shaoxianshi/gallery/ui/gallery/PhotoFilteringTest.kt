package io.github.shaoxianshi.gallery.ui.gallery

import android.net.TestUri
import io.github.shaoxianshi.gallery.core.data.events.EventKind
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.saf.localDate
import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoFilteringTest {
    private val photo = ScannedPhoto(
        uri = TestUri("content://photo/a.jpg"),
        name = "a.jpg",
        relPath = "a.jpg",
        folder = "",
        mimeType = "image/jpeg",
        size = 1,
        lastModified = 1_700_000_000_000L,
        eventIds = setOf(1),
        eventNames = listOf("Trip"),
    )
    private val event = EventEntity(id = 1, name = "Trip", kind = "trip")

    @Test
    fun dateFilterStillWorksWithLazyDateComputation() {
        val onDate = photo.localDate()
        assertEquals(
            listOf(photo),
            filterPhotos(listOf(photo), listOf(event), PhotoFilter(dateFilter = onDate)),
        )
        assertEquals(
            emptyList<ScannedPhoto>(),
            filterPhotos(listOf(photo), listOf(event), PhotoFilter(dateFilter = onDate.plusDays(1))),
        )
    }

    @Test
    fun eventKindFilterStillWorks() {
        assertEquals(
            listOf(photo),
            filterPhotos(listOf(photo), listOf(event), PhotoFilter(eventKindFilter = EventKind.Trip)),
        )
        assertEquals(
            emptyList<ScannedPhoto>(),
            filterPhotos(listOf(photo), listOf(event), PhotoFilter(eventKindFilter = EventKind.Movie)),
        )
    }
}
