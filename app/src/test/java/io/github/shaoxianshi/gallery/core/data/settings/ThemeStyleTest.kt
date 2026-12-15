package io.github.shaoxianshi.gallery.core.data.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeStyleTest {
    @Test
    fun parsesStoredValues() {
        assertEquals(ThemeStyle.Classic, ThemeStyle.fromStorage(ThemeStyle.Classic.name))
        assertEquals(ThemeStyle.Things3, ThemeStyle.fromStorage(ThemeStyle.Things3.name))
    }

    @Test
    fun fallsBackToDefaultForMissingOrUnknownValue() {
        assertEquals(ThemeStyle.Default, ThemeStyle.fromStorage(null))
        assertEquals(ThemeStyle.Default, ThemeStyle.fromStorage("unknown"))
    }
}
