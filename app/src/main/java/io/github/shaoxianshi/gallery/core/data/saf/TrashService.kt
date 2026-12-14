package io.github.shaoxianshi.gallery.core.data.saf

import android.content.ContentUris
import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore

/**
 * 删除优先走系统回收站，失败/不适用才永久删除。
 *
 * SAF 的 document URI 与 MediaStore 的 content URI 是两套东西：
 * 只有能在 MediaStore 里按 `DISPLAY_NAME + RELATIVE_PATH` 找到同一张图时，
 * 才能放心把 MediaStore URI 交给 `createTrashRequest`。
 */
object TrashService {
    /**
     * 准备一个“移到系统回收站”的确认请求。
     *
     * 返回 `null` 表示这批文件不能安全地走系统回收站：API < 30、某个文件不在
     * MediaStore 里、或者 provider 拒绝。调用方这时应退回永久删除的文案。
     */
    fun prepareTrash(context: Context, photos: List<ScannedPhoto>): IntentSender? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || photos.isEmpty()) return null
        return runCatching {
            val uris = photos.map { photo ->
                toMediaStoreUri(context, photo.uri, photo.mimeType)?.also {
                    android.util.Log.d("Gallery", "trash map ${photo.relPath} -> $it")
                } ?: run {
                    android.util.Log.w("Gallery", "trash map miss ${photo.relPath}")
                    return null
                }
            }
            MediaStore.createTrashRequest(
                context.contentResolver,
                uris,
                true,
            ).intentSender
        }.onFailure {
            android.util.Log.w("Gallery", "createTrashRequest 失败", it)
        }.getOrNull()
    }

    /**
     * `primary:Documents/GalleryTest/a.jpg` → MediaStore 里的图片 URI。
     *
     * MediaStore 的 `RELATIVE_PATH` 带尾斜杠；文件名单独匹配。找不到就返回 null，
     * 宁可退回永久删除，也不猜一个 URI 交给系统去删。
     */
    private fun toMediaStoreUri(
        context: Context,
        documentUri: Uri,
        mimeType: String,
    ): Uri? {
        return runCatching {
            val documentId = DocumentsContract.getDocumentId(documentUri)
            val separator = documentId.indexOf(':')
            if (separator <= 0) return null
            val volume = documentId.substring(0, separator)
            val path = documentId.substring(separator + 1)
            val name = path.substringAfterLast('/')
            val relative = path.substringBeforeLast('/', "")
                .let { if (it.isEmpty()) "" else "$it/" }

            val mediaVolume = if (volume == "primary") {
                MediaStore.VOLUME_EXTERNAL_PRIMARY
            } else {
                // SAF 的 volume 字符串与 MediaStore 的 volume 名可能大小写不同，
                // 从系统实际挂载列表里匹配，匹配不到就退回永久删除。
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    MediaStore.getExternalVolumeNames(context)
                        .firstOrNull { it.equals(volume, ignoreCase = true) }
                        ?: return null
                } else {
                    return null
                }
            }
            val collection = when {
                mimeType.startsWith("image/") ->
                    MediaStore.Images.Media.getContentUri(mediaVolume)

                mimeType.startsWith("video/") ->
                    MediaStore.Video.Media.getContentUri(mediaVolume)

                else -> MediaStore.Files.getContentUri(mediaVolume)
            }
            val projection = arrayOf(MediaStore.MediaColumns._ID)
            val selection = "${MediaStore.MediaColumns.DISPLAY_NAME}=? AND " +
                "${MediaStore.MediaColumns.RELATIVE_PATH}=?"
            context.contentResolver.query(
                collection,
                projection,
                selection,
                arrayOf(name, relative),
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    return ContentUris.withAppendedId(collection, cursor.getLong(0))
                }
            }
            android.util.Log.w(
                "Gallery",
                "media query miss volume=$mediaVolume name=$name relative=$relative",
            )
            null
        }.onFailure {
            android.util.Log.w("Gallery", "media query 失败", it)
        }.getOrNull()
    }
}
