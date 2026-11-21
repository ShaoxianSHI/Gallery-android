package io.github.shaoxianshi.gallery.core.data.saf

/**
 * 最小 JPEG EXIF GPS 解析器。
 *
 * 为什么不用 `ExifInterface.latLong`：在测试机上，androidx 与系统 ExifInterface 对同一张
 * 带 GPS 的照片都返回 `0/1,0/1,0/1`，而 exiftool 能读到正确坐标。这里直接按 TIFF/IFD
 * 结构取 GPSLatitude/GPSLongitude，避免依赖该实现。
 *
 * 只处理 JPEG：读取 APP1 里的 TIFF 头、IFD0 的 GPSInfo 指针、GPS IFD 的 1..4 号 tag。
 * 任何越界或格式不符都返回 null，调用方继续退回 ExifInterface。
 */
object GpsExif {
    private const val TAG_GPS_IFD = 0x8825
    private const val TAG_GPS_LATITUDE_REF = 1
    private const val TAG_GPS_LATITUDE = 2
    private const val TAG_GPS_LONGITUDE_REF = 3
    private const val TAG_GPS_LONGITUDE = 4

    /** 返回 `[latitude, longitude]`；没有 GPS 或解析失败返回 null。 */
    fun read(data: ByteArray): DoubleArray? {
        val tiff = findTiffStart(data) ?: return null
        val little = when {
            data[tiff] == 'I'.code.toByte() && data[tiff + 1] == 'I'.code.toByte() -> true
            data[tiff] == 'M'.code.toByte() && data[tiff + 1] == 'M'.code.toByte() -> false
            else -> return null
        }
        val reader = Reader(data, tiff, little)
        if (reader.u16(2) != 0x2A) return null
        val ifd0 = reader.u32(4) ?: return null
        val gpsIfd = reader.findLongTag(ifd0, TAG_GPS_IFD) ?: return null

        val latitude = reader.readDms(gpsIfd, TAG_GPS_LATITUDE) ?: return null
        val longitude = reader.readDms(gpsIfd, TAG_GPS_LONGITUDE) ?: return null
        val latitudeRef = reader.readAscii(gpsIfd, TAG_GPS_LATITUDE_REF)
        val longitudeRef = reader.readAscii(gpsIfd, TAG_GPS_LONGITUDE_REF)

        val signedLatitude = if (latitudeRef.equals("S", ignoreCase = true)) {
            -latitude
        } else {
            latitude
        }
        val signedLongitude = if (longitudeRef.equals("W", ignoreCase = true)) {
            -longitude
        } else {
            longitude
        }
        if (signedLatitude == 0.0 && signedLongitude == 0.0) return null
        if (kotlin.math.abs(signedLatitude) > 90.0) return null
        if (kotlin.math.abs(signedLongitude) > 180.0) return null
        return doubleArrayOf(signedLatitude, signedLongitude)
    }

    /** 找到 JPEG APP1 中 "Exif\0\0" 之后的 TIFF 头偏移。 */
    private fun findTiffStart(data: ByteArray): Int? {
        if (data.size < 4) return null
        if (u8(data, 0) != 0xFF || u8(data, 1) != 0xD8) return null
        var position = 2
        while (position + 4 <= data.size) {
            if (u8(data, position) != 0xFF) {
                position++
                continue
            }
            val marker = u8(data, position + 1)
            if (marker == 0xD8 || marker == 0x01 || marker in 0xD0..0xD7) {
                position += 2
                continue
            }
            if (marker == 0xDA) return null
            val length = (u8(data, position + 2) shl 8) or u8(data, position + 3)
            if (length < 2) return null
            if (marker == 0xE1 && position + 10 <= data.size) {
                val isExif = u8(data, position + 4) == 0x45 &&
                    u8(data, position + 5) == 0x78 &&
                    u8(data, position + 6) == 0x69 &&
                    u8(data, position + 7) == 0x66 &&
                    u8(data, position + 8) == 0x00 &&
                    u8(data, position + 9) == 0x00
                if (isExif) return position + 10
            }
            position += 2 + length
        }
        return null
    }

    private fun u8(data: ByteArray, index: Int): Int {
        return if (index in data.indices) data[index].toInt() and 0xFF else 0
    }

    private class Reader(
        private val data: ByteArray,
        private val start: Int,
        private val little: Boolean,
    ) {
        fun u16(offset: Int): Int? {
            val position = start + offset
            if (position < 0 || position + 2 > data.size) return null
            val first = u8(data, position)
            val second = u8(data, position + 1)
            return if (little) (second shl 8) or first else (first shl 8) or second
        }

        fun u32(offset: Int): Int? {
            val position = start + offset
            if (position < 0 || position + 4 > data.size) return null
            var value = 0L
            for (index in 0..3) {
                val byte = u8(
                    data,
                    if (little) position + 3 - index else position + index,
                )
                value = (value shl 8) or byte.toLong()
            }
            return value.toInt()
        }

        /** 在 IFD 里找 tag，返回它的 value/offset 字段。 */
        fun findValue(ifdOffset: Int, tag: Int): Int? {
            val count = u16(ifdOffset) ?: return null
            if (count <= 0 || count > 4096) return null
            for (index in 0 until count) {
                val entry = ifdOffset + 2 + index * 12
                if (u16(entry) == tag) return u32(entry + 8)
            }
            return null
        }

        fun findLongTag(ifdOffset: Int, tag: Int): Int? {
            val count = u16(ifdOffset) ?: return null
            if (count <= 0 || count > 4096) return null
            for (index in 0 until count) {
                val entry = ifdOffset + 2 + index * 12
                if (u16(entry) == tag) {
                    val type = u16(entry + 2)
                    val valueCount = u32(entry + 4) ?: continue
                    if (type == 4 && valueCount == 1) return u32(entry + 8)
                }
            }
            return null
        }

        fun readDms(ifdOffset: Int, tag: Int): Double? {
            val count = u16(ifdOffset) ?: return null
            if (count <= 0 || count > 4096) return null
            for (index in 0 until count) {
                val entry = ifdOffset + 2 + index * 12
                if (u16(entry) != tag) continue
                if (u16(entry + 2) != 5) return null
                if (u32(entry + 4) != 3) return null
                val offset = u32(entry + 8) ?: return null
                var value = 0.0
                for (part in 0..2) {
                    val numerator = u32(offset + part * 8)
                    val denominator = u32(offset + part * 8 + 4)
                    if (numerator == null || denominator == null) return null
                    if (denominator == 0) return null
                    value += numerator.toDouble() / denominator /
                        when (part) {
                            0 -> 1.0
                            1 -> 60.0
                            else -> 3600.0
                        }
                }
                return value
            }
            return null
        }

        fun readAscii(ifdOffset: Int, tag: Int): String? {
            val count = u16(ifdOffset) ?: return null
            if (count <= 0 || count > 4096) return null
            for (index in 0 until count) {
                val entry = ifdOffset + 2 + index * 12
                if (u16(entry) != tag) continue
                if (u16(entry + 2) != 2) return null
                val length = u32(entry + 4) ?: return null
                if (length !in 1..8) return null
                val builder = StringBuilder()
                for (offset in 0 until length) {
                    val byte = u8(data, start + entry + 8 + offset)
                    if (byte == 0) break
                    builder.append(byte.toChar())
                }
                return builder.toString()
            }
            return null
        }
    }
}
