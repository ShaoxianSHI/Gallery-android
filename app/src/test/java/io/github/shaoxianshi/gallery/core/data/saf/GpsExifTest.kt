package io.github.shaoxianshi.gallery.core.data.saf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GpsExifTest {
    @Test
    fun readsGpsFromExiftoolWrittenJpeg() {
        val bytes = javaClass.getResourceAsStream("/gps_clean.jpg")!!.readBytes()
        val result = GpsExif.read(bytes)!!
        assertEquals(34.2189, result[0], 0.001)
        assertEquals(108.9642, result[1], 0.001)
    }

    @Test
    fun readsGpsFromLittleEndianJpeg() {
        val bytes = javaClass.getResourceAsStream("/gps_le.jpg")!!.readBytes()
        val result = GpsExif.read(bytes)!!
        assertEquals(48.8566, result[0], 0.001)
        assertEquals(2.3522, result[1], 0.001)
    }

    @Test
    fun returnsNullWithoutExif() {
        assertNull(GpsExif.read(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())))
    }
}
