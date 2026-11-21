package io.github.shaoxianshi.gallery.ui.share

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto


internal fun sharePhoto(context: Context, photo: ScannedPhoto) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = photo.mimeType.ifBlank { "image/*" }
        putExtra(Intent.EXTRA_STREAM, photo.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, null))
}

internal fun sharePhotos(context: Context, photos: List<ScannedPhoto>) {
    if (photos.isEmpty()) return
    if (photos.size == 1) {
        sharePhoto(context, photos.first())
        return
    }
    val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
        type = "*/*"
        putParcelableArrayListExtra(
            Intent.EXTRA_STREAM,
            ArrayList(photos.map { it.uri }),
        )
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, null))
}
