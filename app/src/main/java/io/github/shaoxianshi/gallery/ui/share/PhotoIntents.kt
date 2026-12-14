package io.github.shaoxianshi.gallery.ui.share

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import io.github.shaoxianshi.gallery.ExternalViewerActivity
import io.github.shaoxianshi.gallery.R

/** 图库与外部查看器共用的系统 Intent 动作，只依赖 Uri，不依赖库索引。 */
internal fun shareUri(context: Context, uri: Uri, mimeType: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType.ifBlank { "image/*" }
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { context.startActivity(Intent.createChooser(intent, null)) }
}

internal fun editUri(context: Context, uri: Uri, mimeType: String) {
    val intent = Intent(Intent.ACTION_EDIT).apply {
        setDataAndType(uri, mimeType)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    if (intent.resolveActivity(context.packageManager) == null) {
        Toast.makeText(
            context,
            context.getString(R.string.external_view_edit_unavailable),
            Toast.LENGTH_SHORT,
        ).show()
        return
    }
    runCatching { context.startActivity(Intent.createChooser(intent, null)) }
}

internal fun openUriWithOther(context: Context, uri: Uri, mimeType: String) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mimeType)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(intent, null).apply {
        putExtra(
            Intent.EXTRA_EXCLUDE_COMPONENTS,
            arrayOf(ComponentName(context, ExternalViewerActivity::class.java)),
        )
    }
    runCatching { context.startActivity(chooser) }
}
