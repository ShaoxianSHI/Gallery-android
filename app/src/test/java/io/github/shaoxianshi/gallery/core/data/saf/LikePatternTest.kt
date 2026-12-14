package io.github.shaoxianshi.gallery.core.data.saf

import org.junit.Assert.assertEquals
import org.junit.Test

class LikePatternTest {
    @Test
    fun wildcardCharactersAreEscaped() {
        assertEquals("Trip\\_2024/", escapeLikeLiteral("Trip_2024/"))
        assertEquals("100\\%/", escapeLikeLiteral("100%/"))
        assertEquals("a\\\\b/", escapeLikeLiteral("a\\b/"))
        assertEquals("Pictures/Gallery/", escapeLikeLiteral("Pictures/Gallery/"))
    }
}
