package io.github.shaoxianshi.gallery.ui.gallery

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RenameRulesTest {
    @Test
    fun keepsOriginalExtensionWhenInputHasNone() {
        assertEquals("旅行.jpg", resolveRenameTarget("IMG_0001.jpg", " 旅行 "))
        assertEquals("new.jpeg", resolveRenameTarget("IMG.jpeg", "new"))
    }

    @Test
    fun explicitExtensionIsPreserved() {
        assertEquals("IMG.v2", resolveRenameTarget("IMG.jpg", "IMG.v2"))
    }

    @Test
    fun trailingDotIsFixed() {
        assertEquals("IMG.jpg", resolveRenameTarget("IMG.jpg", "IMG."))
        assertEquals("IMG", resolveRenameTarget("IMG", "IMG."))
    }

    @Test
    fun invalidNamesAreRejected() {
        assertNull(resolveRenameTarget("IMG.jpg", ""))
        assertNull(resolveRenameTarget("IMG.jpg", "a/b"))
        assertNull(resolveRenameTarget("IMG.jpg", "a\\b"))
    }
}
