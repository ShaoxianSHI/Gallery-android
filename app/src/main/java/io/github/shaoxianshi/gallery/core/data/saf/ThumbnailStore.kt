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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max

/**
 * 持久缩略图缓存。
 *
 * Coil 对 `content://` 的 SAF 文件不写磁盘缓存（ContentUriFetcher 没有 diskCacheKey），
 * 所以每次冷启动、每次滚回同一张照片都会重新解码原图。这里在应用 cache 里放一份
 * 小图，网格只读小图；原图只在查看器里用。
 */
object ThumbnailStore {
    const val DEFAULT_MAX_EDGE = 512
    private const val DIR_NAME = "thumbnails"
    /** 手机端自己的缓存预算；不使用桌面 config.toml 的 max_cache_bytes。 */
    private const val MAX_CACHE_BYTES = 200L * 1024 * 1024
    // 并发 4 时，快速滑动里可见格子的 ensure 会排在预取后面，出现明显空位；
    // 提高到 6，同时由上层限制预取窗口与在途数量，避免无界解码。
    private val semaphore = Semaphore(6)
    /** 预取单独限流：可见格子的 ensure 不与预取争抢名额。 */
    private val prefetchSemaphore = Semaphore(2)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * 网格每进一格都会在组合阶段查询缩略图文件。文件名的摘要和十六进制编码
     * 只做一次，之后按 `relPath|size|lastModified|maxEdge` 直接命中内存，
     * 组合阶段只剩一次 stat，滚动时主线程几乎零成本。
     */
    private val names = ConcurrentHashMap<String, String>()

    /** 正在生成的任务：同一张照片在多个分组/预取里同时出现时只解码一次。 */
    private val inFlight = ConcurrentHashMap<String, Deferred<File?>>()
    /** 仍为低优先级、可能在信号量上排队的 key；可见请求遇到时改走可见信号量。 */
    private val pendingLowPriority: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /**
     * 按格子像素选缩略图边长。源图略大于显示尺寸最划算：
     * Coil 的 BitmapFactory 采样是 2 的幂，源图 512 缩到 260 仍会先解出 512。
     */
    fun edgeForCell(cellPx: Int): Int = when {
        cellPx <= 272 -> 256
        cellPx <= 400 -> 384
        else -> DEFAULT_MAX_EDGE
    }

    fun cached(
        context: Context,
        photo: ScannedPhoto,
        maxEdge: Int = DEFAULT_MAX_EDGE,
    ): File? {
        val target = fileFor(context, photo, maxEdge)
        return target.takeIf { it.isFile && it.length() > 0L }
    }

    /** 已生成过的缩略图边长，换档时按这个顺序找可用的兜底尺寸。 */
    private val EDGES = intArrayOf(DEFAULT_MAX_EDGE, 384, 256)

    /**
     * 换档（列数变化导致缩略图边长变化）时，新尺寸的缩略图可能还没生成。
     * 这时先用任意已生成的尺寸顶上，避免格子出现一帧空白；新尺寸生成完再替换。
     */
    fun cachedAny(
        context: Context,
        photo: ScannedPhoto,
        preferredEdge: Int = DEFAULT_MAX_EDGE,
    ): File? {
        cached(context, photo, preferredEdge)?.let { return it }
        return EDGES
            .asSequence()
            .filter { it != preferredEdge }
            .firstNotNullOfOrNull { cached(context, photo, it) }
    }

    /**
     * 扫描结束后调用：删除已不在库里的缩略图，并按 LRU 控制总大小。
     * 只做一次，避免每次进格子都列目录。
     */
    fun prune(context: Context, photos: List<ScannedPhoto>) {
        val dir = File(context.cacheDir, DIR_NAME)
        val files = dir.listFiles()?.filter { it.isFile && it.name.endsWith(".jpg") } ?: return
        val keep = HashSet<String>(photos.size * 3)
        photos.forEach { photo ->
            EDGES.forEach { edge -> keep += fileFor(context, photo, edge).name }
        }
        var total = 0L
        files.forEach { file ->
            if (file.name in keep) {
                total += file.length()
            } else {
                file.delete()
            }
        }
        if (total <= MAX_CACHE_BYTES) return
        files.filter { it.name in keep }
            .sortedBy { it.lastModified() }
            .forEach { file ->
                if (total > MAX_CACHE_BYTES) {
                    total -= file.length()
                    file.delete()
                }
            }
    }

    suspend fun ensure(
        context: Context,
        photo: ScannedPhoto,
        maxEdge: Int = DEFAULT_MAX_EDGE,
        lowPriority: Boolean = false,
    ): File? {
        val target = fileFor(context, photo, maxEdge)
        if (target.isFile && target.length() > 0L) return target
        val key = target.path
        if (!lowPriority) {
            // 可见请求：若同一文件的预取还在低优先级队列里排队，不能等它。
            // 直接用可见信号量再解码一次；写入是 temp + rename，两份结果一致。
            val pending = inFlight[key]
            if (pending != null && pendingLowPriority.contains(key)) {
                return createFile(context, photo, maxEdge, target, lowPriority = false)
            }
            pending?.let { return it.await() }
        } else {
            inFlight[key]?.let { return it.await() }
        }
        val job = ioScope.async {
            createFile(context, photo, maxEdge, target, lowPriority)
        }
        val existing = inFlight.putIfAbsent(key, job)
        if (existing != null) {
            job.cancel()
            return existing.await()
        }
        if (lowPriority) pendingLowPriority += key
        return try {
            job.await()
        } finally {
            inFlight.remove(key, job)
            pendingLowPriority -= key
        }
    }

    private suspend fun createFile(
        context: Context,
        photo: ScannedPhoto,
        maxEdge: Int,
        target: File,
        lowPriority: Boolean,
    ): File? = withContext(Dispatchers.IO) {
        if (target.isFile && target.length() > 0L) return@withContext target
        val gate = if (lowPriority) prefetchSemaphore else semaphore
        gate.withPermit {
            // 已拿到许可，不再处于“排队”状态，可见请求可以安全复用这个任务。
            if (lowPriority) pendingLowPriority -= target.path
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
        val identity = buildString(48) {
            append(photo.relPath).append('|')
            append(photo.size).append('|')
            append(photo.lastModified).append('|')
            append(maxEdge)
        }
        val name = names.getOrPut(identity) { sha256Hex(identity).take(40) }
        return File(File(context.cacheDir, DIR_NAME), "$name.jpg")
    }

    private fun sha256Hex(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        val digits = "0123456789abcdef"
        val out = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val b = bytes[i].toInt() and 0xff
            out[i * 2] = digits[b ushr 4]
            out[i * 2 + 1] = digits[b and 0x0f]
        }
        return String(out)
    }
}
