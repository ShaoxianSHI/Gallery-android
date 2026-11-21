package io.github.shaoxianshi.gallery.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.ImageLoader
import coil3.compose.AsyncImage
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.saf.ThumbnailStore
import androidx.compose.ui.res.painterResource

/** 网格/卡片用的缩略图；优先读应用自己的持久缩略图缓存。 */
@Composable
fun CachedPhotoImage(
    photo: ScannedPhoto,
    imageLoader: ImageLoader,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val context = LocalContext.current
    var thumbnail by remember(photo.uri, photo.size, photo.lastModified) {
        mutableStateOf(ThumbnailStore.cached(context, photo))
    }
    var failed by remember(photo.uri, photo.size, photo.lastModified) {
        mutableStateOf(false)
    }
    LaunchedEffect(photo.uri, photo.size, photo.lastModified) {
        if (thumbnail == null && !failed) {
            val file = ThumbnailStore.ensure(context, photo)
            if (file == null) failed = true else thumbnail = file
        }
    }
    val model: Any? = thumbnail ?: if (failed) photo.uri else null
    if (model != null) {
        AsyncImage(
            model = model,
            imageLoader = imageLoader,
            contentDescription = contentDescription,
            contentScale = contentScale,
            error = painterResource(R.drawable.ic_broken_image),
            fallback = painterResource(R.drawable.ic_broken_image),
            modifier = modifier.fillMaxSize(),
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
    }
}
