package io.github.shaoxianshi.gallery.core.data.places

import org.junit.Assert.assertEquals
import org.junit.Test

class Gcj02Test {
    @Test
    fun convertsMainlandCoordinate() {
        val (lat, lon) = Gcj02.wgsToGcj(34.2508, 108.9837)
        assertEquals(34.24931019075474, lat, 0.0000001)
        assertEquals(108.98850335523622, lon, 0.0000001)
    }

    @Test
    fun leavesOverseasCoordinateUntouched() {
        val (lat, lon) = Gcj02.wgsToGcj(48.8584, 2.2945)
        assertEquals(48.8584, lat, 0.0)
        assertEquals(2.2945, lon, 0.0)
    }
}
