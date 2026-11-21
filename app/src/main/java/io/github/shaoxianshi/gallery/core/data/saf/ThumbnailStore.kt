package io.github.shaoxianshi.gallery.core.data.saf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.media.MediaMetadataRetriever
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import kotlin.math.max

/**
 * 持久缩略图缓存。
 *
 * Coil 对 `content://` 的 SAF 文件不写磁盘缓存（ContentUriFetcher 没有 diskCacheKey），
 * 所以每次冷启动、每次滚回同一张照片都会重新解码原图。这里在应用 cache 里放一份
 * 512px 的小图，网格只读小图；原图只在查看器里用。
 */
object ThumbnailStore {
    private const val MAX_EDGE = 512
    private const val DIR_NAME = "thumbnails"
    private val semaphore = Semaphore(4)

    fun cached(context: Context, photo: ScannedPhoto, maxEdge: Int = MAX_EDGE): File? {
        val file = fileFor(context, photo, maxEdge)
        return file.takeIf { it.isFile && it.length() > 0L }
    }

    suspend fun ensure(
        context: Context,
        photo: ScannedPhoto,
        maxEdge: Int = MAX_EDGE,
    ): File? = withContext(Dispatchers.IO) {
        val target = fileFor(context, photo, maxEdge)
        if (target.isFile && target.length() > 0L) return@withContext target
        semaphore.withPermit {
            if (target.isFile && target.length() > 0L) return@withPermit target
            val bitmap = runCatching { decode(context, photo, maxEdge) }.getOrNull()
                ?: return@withPermit null
            try {
                val scaled = scaleDown(bitmap, maxEdge)
                target.parentFile?.mkdirs()
                val temp = File(target.parentFile, "${target.name}.tmp")
                temp.outputStream().use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 86, out)
                }
                if (scaled !== bitmap) scaled.recycle()
                if (temp.length() <= 0L) {
                    temp.delete()
                    return@withPermit null
                }
                if (target.exists()) target.delete()
                temp.renameTo(target)
                target.takeIf { it.isFile && it.length() > 0L }
            } finally {
                bitmap.recycle()
            }
        }
    }

    private fun decode(context: Context, photo: ScannedPhoto, maxEdge: Int): Bitmap? {
        if (photo.isVideo) return decodeVideo(context, photo, maxEdge)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, photo.uri)
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val sample = max(1, max(info.size.width, info.size.height) / maxEdge)
                decoder.setTargetSampleSize(sample)
            }
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(photo.uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        val sample = max(1, max(bounds.outWidth, bounds.outHeight) / maxEdge)
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return context.contentResolver.openInputStream(photo.uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        }
    }

    private fun decodeVideo(context: Context, photo: ScannedPhoto, maxEdge: Int): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, photo.uri)
            val width = photo.width?.takeIf { it > 0 } ?: maxEdge
            val height = photo.height?.takeIf { it > 0 } ?: maxEdge
            val scale = max(width, height).toFloat() / maxEdge
            val targetWidth = (width / scale).toInt().coerceAtLeast(1)
            val targetHeight = (height / scale).toInt().coerceAtLeast(1)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                retriever.getScaledFrameAtTime(
                    0,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    targetWidth,
                    targetHeight,
                )
            } else {
                retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun scaleDown(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxEdge && height <= maxEdge) return bitmap
        val ratio = maxEdge.toFloat() / max(width, height)
        return Bitmap.createScaledBitmap(
            bitmap,
            (width * ratio).toInt().coerceAtLeast(1),
            (height * ratio).toInt().coerceAtLeast(1),
            true,
        )
    }

    private fun fileFor(context: Context, photo: ScannedPhoto, maxEdge: Int): File {
        val dir = File(context.cacheDir, DIR_NAME)
        val key = sha256(
            "${photo.relPath}|${photo.size}|${photo.lastModified}|$maxEdge",
        )
        return File(dir, "$key.jpg")
    }

    private fun sha256(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }.take(40)
    }
}
