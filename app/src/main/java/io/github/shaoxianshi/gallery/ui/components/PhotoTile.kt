package io.github.shaoxianshi.gallery.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.saf.ThumbnailStore
import io.github.shaoxianshi.gallery.core.data.saf.isVideo
import java.io.File

@Composable
fun PhotoTile(
    photo: ScannedPhoto,
    imageLoader: ImageLoader,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    thumbnailEdge: Int = ThumbnailStore.DEFAULT_MAX_EDGE,
    tileSizePx: Int = 0,
    onLongClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var thumbnail by remember(photo.uri, photo.size, photo.lastModified, thumbnailEdge) {
        mutableStateOf(ThumbnailStore.cached(context, photo, thumbnailEdge))
    }
    var thumbnailFailed by remember(photo.uri, photo.size, photo.lastModified, thumbnailEdge) {
        mutableStateOf(false)
    }
    LaunchedEffect(photo.uri, photo.size, photo.lastModified, thumbnailEdge) {
        if (thumbnail == null && !thumbnailFailed) {
            val file = ThumbnailStore.ensure(context, photo, thumbnailEdge)
            if (file == null) {
                thumbnailFailed = true
            } else {
                thumbnail = file
            }
        }
    }
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        val model: Any? = thumbnail ?: if (thumbnailFailed) photo.uri else null
        // 预取和格子必须用同一套请求参数（尺寸 + memoryCacheKey），
        // 否则预取解出来的位图无法被这里直接命中。
        val imageRequest = remember(model, tileSizePx) {
            val data = model
            when {
                data == null -> null
                data is File && tileSizePx > 0 -> ImageRequest.Builder(context)
                    .data(data)
                    .size(tileSizePx)
                    .memoryCacheKey(ThumbnailStore.gridMemoryKey(data, tileSizePx))
                    .build()

                tileSizePx > 0 -> ImageRequest.Builder(context)
                    .data(data)
                    .size(tileSizePx)
                    .build()

                else -> data
            }
        }
        if (imageRequest != null) {
            AsyncImage(
                model = imageRequest,
                imageLoader = imageLoader,
                contentDescription = photo.name,
                contentScale = ContentScale.Crop,
                error = painterResource(R.drawable.ic_broken_image),
                fallback = painterResource(R.drawable.ic_broken_image),
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
        }
        if (photo.isVideo) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .background(
                        Color.Black.copy(alpha = 0.55f),
                        RoundedCornerShape(6.dp),
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
                photo.durationMs?.takeIf { it > 0 }?.let { duration ->
                    Text(
                        text = formatDuration(duration),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .background(Color(0xFF2F6F5E), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

private fun formatDuration(milliseconds: Long): String {
    val totalSeconds = milliseconds / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}
