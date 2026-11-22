package io.github.shaoxianshi.gallery.core.data.saf

import android.content.Context
import android.content.Intent
import android.net.Uri

internal fun persistPermission(context: Context, uri: Uri) {
    val readWrite = Intent.FLAG_GRANT_READ_URI_PERMISSION or
        Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    val ok = runCatching {
        context.contentResolver.takePersistableUriPermission(uri, readWrite)
    }.isSuccess || runCatching {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
    }.isSuccess
    if (!ok) {
        // 有些 provider 只给一次性授权；仍然可以探测，只是重启后要重新选。
        android.util.Log.w("Gallery", "无法持久化 SAF 授权：$uri")
    }
}
