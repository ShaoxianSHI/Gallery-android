package io.github.shaoxianshi.gallery.core.data.saf

import android.content.Context
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * 只读 EXIF 基础字段。失败就当没有 —— 一张坏图不该让整次扫描失败。
 *
 * 目前读：拍摄时间、相机型号、镜头、宽高。写回不在这里（手机端 v1 不写元数据）。
 */
object SafMetadataReader {
    data class Metadata(
        val capturedAt: Long? = null,
        val camera: String? = null,
        val lens: String? = null,
        val width: Int? = null,
        val height: Int? = null,
        val latitude: Double? = null,
        val longitude: Double? = null,
        val durationMs: Long? = null,
    )

    private val DATE_FORMAT = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).apply {
        isLenient = true
    }

    fun read(context: Context, uri: Uri, mimeType: String): Metadata {
        if (mimeType.startsWith("video/")) {
            return readVideoMetadata(context, uri)
        }
        if (!mimeType.startsWith("image/")) return Metadata()
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val bytes = readHeader(stream)
                val parsedGps = GpsExif.read(bytes)
                val exif = ExifInterface(java.io.ByteArrayInputStream(bytes))
                val captured = (exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                    ?: exif.getAttribute(ExifInterface.TAG_DATETIME))
                    ?.let { raw -> runCatching { DATE_FORMAT.parse(raw)?.time }.getOrNull() }
                val width = firstPositive(
                    exif.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, 0),
                    exif.getAttributeInt(ExifInterface.TAG_PIXEL_X_DIMENSION, 0),
                )
                val height = firstPositive(
                    exif.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, 0),
                    exif.getAttributeInt(ExifInterface.TAG_PIXEL_Y_DIMENSION, 0),
                )
                val latLong = parsedGps ?: exif.latLong
                Metadata(
                    capturedAt = captured,
                    camera = exif.getAttribute(ExifInterface.TAG_MODEL)
                        ?.trim()
                        ?.takeIf { it.isNotEmpty() }
                        ?: exif.getAttribute(ExifInterface.TAG_MAKE)?.trim()?.takeIf { it.isNotEmpty() },
                    lens = exif.getAttribute(ExifInterface.TAG_LENS_MODEL)
                        ?.trim()
                        ?.takeIf { it.isNotEmpty() },
                    width = width,
                    height = height,
                    latitude = latLong?.getOrNull(0),
                    longitude = latLong?.getOrNull(1),
                )
            } ?: Metadata()
        }.getOrDefault(Metadata())
    }

    /** 只读文件头；EXIF/GPS 都在 JPEG 前部，避免为每张照片读整个文件。 */
    private fun readHeader(stream: java.io.InputStream): ByteArray {
        val bytes = ByteArray(512 * 1024)
        var total = 0
        while (total < bytes.size) {
            val read = stream.read(bytes, total, bytes.size - total)
            if (read <= 0) break
            total += read
        }
        return bytes.copyOf(total)
    }

    private fun firstPositive(vararg values: Int): Int? {
        return values.firstOrNull { it > 0 }
    }

    private fun readVideoMetadata(context: Context, uri: Uri): Metadata {
        val retriever = android.media.MediaMetadataRetriever()
        return runCatching {
            retriever.setDataSource(context, uri)
            fun key(name: Int): String? {
                return retriever.extractMetadata(name)
            }
            Metadata(
                durationMs = key(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull(),
                width = key(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    ?.toIntOrNull(),
                height = key(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    ?.toIntOrNull(),
            )
        }.getOrDefault(Metadata()).also {
            runCatching { retriever.release() }
        }
    }
}
