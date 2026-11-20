package io.github.shaoxianshi.gallery.core.data.saf

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import io.github.shaoxianshi.gallery.core.collation.PinyinKey
import io.github.shaoxianshi.gallery.core.data.places.PlaceCatalog
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** 扫描结果里的一张照片或视频。只读；不包含缩略图。 */
data class ScannedPhoto(
    val uri: Uri,
    val name: String,
    val relPath: String,
    val folder: String,
    val mimeType: String,
    val size: Long,
    val lastModified: Long,
    val capturedAt: Long? = null,
    val camera: String? = null,
    val lens: String? = null,
    val width: Int? = null,
    val height: Int? = null,
    val city: String? = null,
    val region: String? = null,
    val country: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val durationMs: Long? = null,
    val namePinyin: String? = null,
)

/** 有 EXIF 拍摄时间就用它；没有就退回文件修改时间。 */
fun ScannedPhoto.localDate(): LocalDate {
    return Instant.ofEpochMilli(capturedAt ?: lastModified)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
}

/** 排序/展示用的时间戳。 */
val ScannedPhoto.displayTime: Long
    get() = capturedAt ?: lastModified

val ScannedPhoto.isVideo: Boolean
    get() = mimeType.startsWith("video/")

data class ScanResult(
    val photos: List<ScannedPhoto>,
    val folderCount: Int,
    val error: String? = null,
) {
    val ok: Boolean get() = error == null
}

/**
 * 递归遍历 SAF 目录，收集图片与视频。
 *
 * **只做结构扫描**：不读 EXIF、不生成缩略图、不写任何文件。  
 * `.gallery` 与其他点目录跳过；视频按 MIME 或扩展名识别。
 */
object SafPhotoScanner {
    private val IMAGE_EXTENSIONS = setOf(
        "jpg", "jpeg", "png", "webp", "heic", "heif", "gif", "bmp", "avif", "tif", "tiff",
    )
    private val VIDEO_EXTENSIONS = setOf(
        "mp4", "mov", "m4v", "avi", "3gp", "mkv", "webm",
    )

    private val CHILD_COLUMNS = arrayOf(
        Document.COLUMN_DISPLAY_NAME,
        Document.COLUMN_MIME_TYPE,
        Document.COLUMN_DOCUMENT_ID,
        Document.COLUMN_SIZE,
        Document.COLUMN_LAST_MODIFIED,
    )

    fun scan(
        context: Context,
        treeUri: Uri,
        withMetadata: Boolean = true,
    ): ScanResult {
        return try {
            scanOrThrow(context, treeUri, withMetadata)
        } catch (error: Exception) {
            ScanResult(
                photos = emptyList(),
                folderCount = 0,
                error = error.message ?: error::class.java.simpleName,
            )
        }
    }

    /**
     * 第二阶段：给一张已经进索引的照片补 EXIF / GPS / 视频时长。
     * 失败就原样返回，不影响结构网格。
     */
    fun enrich(context: Context, photo: ScannedPhoto): ScannedPhoto {
        return runCatching {
            val metadata = SafMetadataReader.read(context, photo.uri, photo.mimeType)
            val place = if (metadata.latitude != null && metadata.longitude != null) {
                PlaceCatalog.nearest(context, metadata.latitude, metadata.longitude)
            } else {
                null
            }
            photo.copy(
                capturedAt = metadata.capturedAt ?: photo.capturedAt,
                camera = metadata.camera ?: photo.camera,
                lens = metadata.lens ?: photo.lens,
                width = metadata.width ?: photo.width,
                height = metadata.height ?: photo.height,
                city = place?.city ?: photo.city,
                region = place?.region ?: photo.region,
                country = place?.country ?: photo.country,
                latitude = metadata.latitude ?: photo.latitude,
                longitude = metadata.longitude ?: photo.longitude,
                durationMs = metadata.durationMs ?: photo.durationMs,
            )
        }.getOrDefault(photo)
    }

    private fun scanOrThrow(
        context: Context,
        treeUri: Uri,
        withMetadata: Boolean,
    ): ScanResult {
        val resolver: ContentResolver = context.contentResolver
        val rootId = DocumentsContract.getTreeDocumentId(treeUri)
        val queue = ArrayDeque<Node>()
        queue.add(Node(rootId, ""))
        val photos = mutableListOf<ScannedPhoto>()
        var folderCount = 0

        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
                treeUri,
                node.documentId,
            )
            resolver.query(childrenUri, CHILD_COLUMNS, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndexOrThrow(Document.COLUMN_DISPLAY_NAME)
                val mimeIndex = cursor.getColumnIndexOrThrow(Document.COLUMN_MIME_TYPE)
                val idIndex = cursor.getColumnIndexOrThrow(Document.COLUMN_DOCUMENT_ID)
                val sizeIndex = cursor.getColumnIndexOrThrow(Document.COLUMN_SIZE)
                val modifiedIndex = cursor.getColumnIndexOrThrow(Document.COLUMN_LAST_MODIFIED)
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameIndex) ?: continue
                    val mime = cursor.getString(mimeIndex) ?: ""
                    val documentId = cursor.getString(idIndex) ?: continue
                    if (name.startsWith(".")) continue

                    val relPath = if (node.relPath.isEmpty()) name else "${node.relPath}/$name"
                    if (mime == Document.MIME_TYPE_DIR) {
                        folderCount += 1
                        queue.add(Node(documentId, relPath))
                        continue
                    }
                    if (!isMedia(name, mime)) continue

                    val documentUri = DocumentsContract.buildDocumentUriUsingTree(
                        treeUri,
                        documentId,
                    )
                    val metadata = if (withMetadata) {
                        SafMetadataReader.read(context, documentUri, mime)
                    } else {
                        SafMetadataReader.Metadata()
                    }
                    val place = if (withMetadata && metadata.latitude != null && metadata.longitude != null) {
                        PlaceCatalog.nearest(context, metadata.latitude, metadata.longitude)
                    } else {
                        null
                    }
                    photos += ScannedPhoto(
                        uri = documentUri,
                        name = name,
                        relPath = relPath,
                        folder = node.relPath,
                        mimeType = mime,
                        size = cursor.getLong(sizeIndex),
                        lastModified = cursor.getLong(modifiedIndex),
                        capturedAt = metadata.capturedAt,
                        camera = metadata.camera,
                        lens = metadata.lens,
                        width = metadata.width,
                        height = metadata.height,
                        city = place?.city,
                        region = place?.region,
                        country = place?.country,
                        latitude = metadata.latitude,
                        longitude = metadata.longitude,
                        durationMs = metadata.durationMs,
                        namePinyin = PinyinKey.of(name),
                    )
                }
            }
        }

        photos.sortBy { it.name.lowercase() }
        return ScanResult(photos = photos, folderCount = folderCount)
    }

    private fun isMedia(name: String, mime: String): Boolean {
        val lowerMime = mime.lowercase()
        if (lowerMime.startsWith("image/") || lowerMime.startsWith("video/")) {
            return true
        }
        val extension = name.substringAfterLast('.', "").lowercase()
        return extension in IMAGE_EXTENSIONS || extension in VIDEO_EXTENSIONS
    }

    private data class Node(
        val documentId: String,
        val relPath: String,
    )
}
