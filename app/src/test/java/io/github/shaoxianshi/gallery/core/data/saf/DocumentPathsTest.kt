package io.github.shaoxianshi.gallery.core.data.saf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DocumentPathsTest {
    @Test
    fun parentOfRootLevelFileIsTheVolumeRoot() {
        assertEquals("primary:", DocumentPaths.parentDocumentId("primary:IMG_0001.jpg"))
        assertEquals(
            "primary:DCIM/Camera",
            DocumentPaths.parentDocumentId("primary:DCIM/Camera/IMG_0001.jpg"),
        )
        assertNull(DocumentPaths.parentDocumentId("no-volume"))
    }

    @Test
    fun childOfStorageRootHasNoExtraSlash() {
        assertEquals("primary:Trip", DocumentPaths.childDocumentId("primary:", "Trip"))
        assertEquals("primary:", DocumentPaths.childDocumentId("primary:", ""))
        assertEquals(
            "primary:Documents/Gallery/Trip/2024",
            DocumentPaths.childDocumentId("primary:Documents/Gallery", "Trip/2024"),
        )
        assertNull(DocumentPaths.childDocumentId("primary:", "../outside"))
    }
}
