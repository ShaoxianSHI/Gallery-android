package io.github.shaoxianshi.gallery.core.data.saf

import android.Manifest
import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.provider.MediaStore
import androidx.core.content.ContextCompat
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
    val favorite: Boolean = false,
    val eventId: Long? = null,
    val eventName: String? = null,
    /** 当前照片所属的全部事件；桌面 events.db 是多对多。 */
    val eventIds: Set<Long> = emptySet(),
    val eventNames: List<String> = emptyList(),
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
    val folders: List<String> = emptyList(),
    val folderCount: Int = folders.size,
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
        if (!withMetadata) {
            scanMediaStore(context, treeUri)?.let { return it }
            android.util.Log.d("Gallery", "media store fast path unavailable; fallback SAF")
        }
        return try {
            scanOrThrow(context, treeUri, withMetadata)
        } catch (error: Exception) {
            ScanResult(
                photos = emptyList(),
                folders = emptyList(),
                folderCount = 0,
                error = error.message ?: error::class.java.simpleName,
            )
        }
    }

    /**
     * 快速路径：库在 primary 存储、且已授予媒体读取权限时，直接查 MediaStore。
     *
     * 10,000 个文件用 SAF 逐行走 cursor 要一分多钟；MediaStore 是系统索引，通常几秒。
     * 拿不到权限、不是 primary、或查询为空时返回 null，调用方退回 SAF。
     */
    private fun scanMediaStore(context: Context, treeUri: Uri): ScanResult? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        if (!hasMediaReadPermission(context)) return null
        return runCatching {
            val treeId = DocumentsContract.getTreeDocumentId(treeUri)
            val separator = treeId.indexOf(':')
            if (separator <= 0) return null
            if (treeId.substring(0, separator) != "primary") return null
            val rootPath = treeId.substring(separator + 1).trim('/')
            val prefix = if (rootPath.isEmpty()) "" else "$rootPath/"
            val collection = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val projection = mutableListOf(
                MediaStore.Files.FileColumns.DISPLAY_NAME,
                MediaStore.Files.FileColumns.MIME_TYPE,
                MediaStore.Files.FileColumns.SIZE,
                MediaStore.Files.FileColumns.DATE_MODIFIED,
                MediaStore.Files.FileColumns.RELATIVE_PATH,
                // 马赛克按真实宽高比拼行。结构扫描如果不带尺寸，首次进入库会先按
                // 1:1 排一遍，等 EXIF 补全后再重排，看起来就是布局闪一下。
                MediaStore.Files.FileColumns.WIDTH,
                MediaStore.Files.FileColumns.HEIGHT,
                MediaStore.Files.FileColumns.DATE_TAKEN,
            ).apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    add(MediaStore.Files.FileColumns.IS_TRASHED)
                }
            }.toTypedArray()
            val selection = if (prefix.isEmpty()) {
                null
            } else {
                "${MediaStore.Files.FileColumns.RELATIVE_PATH} LIKE ? ESCAPE '\\'"
            }
            val selectionArgs = if (prefix.isEmpty()) {
                null
            } else {
                arrayOf("${escapeLikeLiteral(prefix)}%")
            }
            val photos = mutableListOf<ScannedPhoto>()
            val folderCandidates = HashSet<String>()
            context.contentResolver.query(
                collection,
                projection,
                selection,
                selectionArgs,
                null,
            )?.use { cursor ->
                val nameIndex = cursor.getColumnIndexOrThrow(
                    MediaStore.Files.FileColumns.DISPLAY_NAME,
                )
                val mimeIndex = cursor.getColumnIndexOrThrow(
                    MediaStore.Files.FileColumns.MIME_TYPE,
                )
                val sizeIndex = cursor.getColumnIndexOrThrow(
                    MediaStore.Files.FileColumns.SIZE,
                )
                val modifiedIndex = cursor.getColumnIndexOrThrow(
                    MediaStore.Files.FileColumns.DATE_MODIFIED,
                )
                val relativeIndex = cursor.getColumnIndexOrThrow(
                    MediaStore.Files.FileColumns.RELATIVE_PATH,
                )
                val widthIndex = cursor.getColumnIndex(MediaStore.Files.FileColumns.WIDTH)
                val heightIndex = cursor.getColumnIndex(MediaStore.Files.FileColumns.HEIGHT)
                val takenIndex = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATE_TAKEN)
                val trashedIndex = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.IS_TRASHED)
                } else {
                    -1
                }
                while (cursor.moveToNext()) {
                    if (trashedIndex >= 0 && cursor.getInt(trashedIndex) != 0) continue
                    val name = cursor.getString(nameIndex) ?: continue
                    if (name.startsWith(".")) continue
                    val relative = cursor.getString(relativeIndex) ?: ""
                    // LIKE 对 ASCII 不区分大小写；这里再做一次逐字符精确匹配。
                    if (!relative.startsWith(prefix)) continue
                    if (relative.split('/').any { it.startsWith(".") }) continue
                    val relFolder = relative.removePrefix(prefix).removeSuffix("/")
                    // 文件夹直接从 RELATIVE_PATH 推导，不必再逐目录遍历 SAF（目录多时很慢）。
                    if (relFolder.isNotBlank()) {
                        folderCandidates += relFolder
                        var parent = relFolder
                        while ('/' in parent) {
                            parent = parent.substringBeforeLast('/')
                            folderCandidates += parent
                        }
                    }
                    val mime = cursor.getString(mimeIndex) ?: ""
                    val size = cursor.getLong(sizeIndex)
                    if (!isMedia(name, mime)) continue
                    val relPath = if (relFolder.isEmpty()) name else "$relFolder/$name"
                    val documentId = "primary:$relative$name"
                    val width = widthIndex.takeIf { it >= 0 }
                        ?.let { cursor.getInt(it) }
                        ?.takeIf { it > 0 }
                    val height = heightIndex.takeIf { it >= 0 }
                        ?.let { cursor.getInt(it) }
                        ?.takeIf { it > 0 }
                    val capturedAt = takenIndex.takeIf { it >= 0 }
                        ?.let { cursor.getLong(it) }
                        ?.takeIf { it > 0 }
                    photos += ScannedPhoto(
                        uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId),
                        name = name,
                        relPath = relPath,
                        folder = relFolder,
                        mimeType = mime,
                        size = size,
                        lastModified = cursor.getLong(modifiedIndex) * 1000L,
                        capturedAt = capturedAt,
                        width = width,
                        height = height,
                        namePinyin = PinyinKey.of(name),
                    )
                }
            }
            if (photos.isEmpty()) {
                android.util.Log.d("Gallery", "media store fast path: 0 rows")
                null
            } else {
                android.util.Log.d("Gallery", "media store fast path: ${photos.size} rows")
                photos.sortBy { it.namePinyin ?: PinyinKey.of(it.name) }
                val folders = folderCandidates.sorted().ifEmpty {
                    // 只有 MediaStore 一行都没有时才退回逐目录遍历（例如空库）。
                    collectFolders(context, treeUri)
                }
                ScanResult(
                    photos = photos,
                    folders = folders,
                    folderCount = folders.size,
                )
            }
        }.getOrNull()
    }

    /** 只遍历目录，补齐 MediaStore 快速路径看不到的空相册。 */
    private fun collectFolders(context: Context, treeUri: Uri): List<String> {
        return runCatching {
            val resolver = context.contentResolver
            val rootId = DocumentsContract.getTreeDocumentId(treeUri)
            val queue = ArrayDeque<Node>()
            queue.add(Node(rootId, ""))
            val folders = mutableListOf<String>()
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
                    while (cursor.moveToNext()) {
                        val name = cursor.getString(nameIndex) ?: continue
                        if (name.startsWith(".")) continue
                        if (cursor.getString(mimeIndex) != Document.MIME_TYPE_DIR) continue
                        val documentId = cursor.getString(idIndex) ?: continue
                        val relPath = if (node.relPath.isEmpty()) {
                            name
                        } else {
                            "${node.relPath}/$name"
                        }
                        folders += relPath
                        queue.add(Node(documentId, relPath))
                    }
                }
            }
            folders
        }.getOrDefault(emptyList())
    }

    private fun hasMediaReadPermission(context: Context): Boolean {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        return permissions.all {
            ContextCompat.checkSelfPermission(context, it) ==
                PackageManager.PERMISSION_GRANTED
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
        val folders = mutableListOf<String>()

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
                        folders += relPath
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
        return ScanResult(photos = photos, folders = folders, folderCount = folders.size)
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
