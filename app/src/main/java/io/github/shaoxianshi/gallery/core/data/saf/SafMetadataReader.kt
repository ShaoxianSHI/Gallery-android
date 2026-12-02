package io.github.shaoxianshi.gallery.core.data.saf

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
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

    /** DateTimeFormatter 不可变、线程安全，避免共享 SimpleDateFormat 的并发解析问题。 */
    private val DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss", Locale.US)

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
                    ?.let(::parseExifDate)
                val rawWidth = firstPositive(
                    exif.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, 0),
                    exif.getAttributeInt(ExifInterface.TAG_PIXEL_X_DIMENSION, 0),
                )
                val rawHeight = firstPositive(
                    exif.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, 0),
                    exif.getAttributeInt(ExifInterface.TAG_PIXEL_Y_DIMENSION, 0),
                )
                // EXIF 的宽高是传感器方向；旋转 90/270 时按显示方向交换，
                // 否则竖拍照片在马赛克布局里会被当成横图。
                val orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
                val swap = orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
                    orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
                    orientation == ExifInterface.ORIENTATION_TRANSVERSE ||
                    orientation == ExifInterface.ORIENTATION_ROTATE_270
                // HEIC / PNG 经常没有 EXIF 宽高；用解码边界补上，
                // 否则马赛克会把这些照片当成 1:1。
                val bounds = if (rawWidth == null || rawHeight == null) {
                    readImageBounds(context, uri)
                } else {
                    null
                }
                val resolvedWidth = rawWidth ?: bounds?.first
                val resolvedHeight = rawHeight ?: bounds?.second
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
                    width = if (swap) resolvedHeight else resolvedWidth,
                    height = if (swap) resolvedWidth else resolvedHeight,
                    latitude = latLong?.getOrNull(0),
                    longitude = latLong?.getOrNull(1),
                )
            } ?: Metadata()
        }.getOrDefault(Metadata())
    }

    /** 只读图片头，拿真实像素宽高；HEIC / PNG 的 EXIF 常常没有尺寸。 */
    private fun readImageBounds(context: Context, uri: Uri): Pair<Int, Int>? {
        return runCatching {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }
            if (options.outWidth > 0 && options.outHeight > 0) {
                options.outWidth to options.outHeight
            } else {
                null
            }
        }.getOrNull()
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

    private fun parseExifDate(raw: String): Long? {
        return runCatching {
            LocalDateTime.parse(raw.trim(), DATE_FORMAT)
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        }.getOrNull()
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
            val rawWidth = key(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull()
            val rawHeight = key(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull()
            val rotation = key(
                android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION,
            )?.toIntOrNull() ?: 0
            val swap = rotation % 180 != 0
            Metadata(
                durationMs = key(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull(),
                width = if (swap) rawHeight else rawWidth,
                height = if (swap) rawWidth else rawHeight,
            )
        }.getOrDefault(Metadata()).also {
            runCatching { retriever.release() }
        }
    }
}
