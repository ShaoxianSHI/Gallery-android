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
import coil3.compose.useExistingImageAsPlaceholder
import coil3.request.ImageRequest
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
    thumbnailEdge: Int = ThumbnailStore.DEFAULT_MAX_EDGE,
) {
    val context = LocalContext.current
    // 与 PhotoTile 一致：首选精确尺寸，没有则复用任意已生成的尺寸，避免空位闪烁。
    var thumbnail by remember(photo.uri, photo.size, photo.lastModified, thumbnailEdge) {
        mutableStateOf(
            ThumbnailStore.cached(context, photo, thumbnailEdge)
                ?: ThumbnailStore.cachedAny(context, photo, thumbnailEdge),
        )
    }
    var failed by remember(photo.uri, photo.size, photo.lastModified, thumbnailEdge) {
        mutableStateOf(false)
    }
    LaunchedEffect(photo.uri, photo.size, photo.lastModified, thumbnailEdge) {
        if (!failed) {
            val file = ThumbnailStore.ensure(context, photo, thumbnailEdge)
            if (file == null) {
                if (thumbnail == null) failed = true
            } else {
                thumbnail = file
            }
        }
    }
    val imageRequest = remember(thumbnail, failed, thumbnailEdge) {
        val data = thumbnail ?: if (failed) photo.uri else null
        data?.let {
            ImageRequest.Builder(context)
                .data(it)
                .size(thumbnailEdge)
                .useExistingImageAsPlaceholder(true)
                .build()
        }
    }
    if (imageRequest != null) {
        AsyncImage(
            model = imageRequest,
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
