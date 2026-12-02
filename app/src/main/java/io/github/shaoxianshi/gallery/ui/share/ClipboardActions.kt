package io.github.shaoxianshi.gallery.ui.share

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto

/** 复制纯文本（路径、筛选条件等）。 */
internal fun copyTextToClipboard(context: Context, text: String) {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    manager.setPrimaryClip(ClipData.newPlainText("Gallery", text))
    toastCopied(context)
}

/** 把照片 URI 以多 Item ClipData 复制，方便粘贴到文件管理器或聊天应用。 */
internal fun copyPhotoUrisToClipboard(context: Context, photos: List<ScannedPhoto>): Boolean {
    val first = photos.firstOrNull() ?: return false
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newUri(context.contentResolver, "Gallery", first.uri)
    photos.drop(1).forEach { clip.addItem(ClipData.Item(it.uri)) }
    manager.setPrimaryClip(clip)
    toastCopied(context)
    return true
}

private fun toastCopied(context: Context) {
    Toast.makeText(context, context.getString(R.string.copied), Toast.LENGTH_SHORT).show()
}
