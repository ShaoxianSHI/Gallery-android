package io.github.shaoxianshi.gallery.ui.dialogs

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.ui.components.PackageIcon
import io.github.shaoxianshi.gallery.ui.components.appLabel
import io.github.shaoxianshi.gallery.ui.components.resolveMovieAppPackage
import io.github.shaoxianshi.gallery.ui.components.resolvePhotoViewerPackage

/**
 * 一张照片同时绑定了影片链接时的打开方式。
 *
 * 每一行左侧是真正会启动的外部应用图标：图片行是系统默认看图应用，
 * 链接行是 deep link App（YouTube / B 站 / 抖音等），没装就退回默认浏览器。
 */
@Composable
internal fun ExternalOpenDialog(
    photos: List<ScannedPhoto>,
    event: EventEntity,
    movieSite: String?,
    allowAdultSources: Boolean,
    onOpenImage: () -> Unit,
    onOpenLink: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val imagePackage = remember(photos) {
        photos.firstOrNull()?.let { resolvePhotoViewerPackage(context, it) }
    }
    val linkPackage = remember(event, movieSite, allowAdultSources) {
        resolveMovieAppPackage(context, event, movieSite, allowAdultSources)
    }
    val imageLabel = remember(imagePackage) { appLabel(context, imagePackage) }
    val linkLabel = remember(linkPackage) { appLabel(context, linkPackage) }

    GalleryAlertDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.external_open_title),
        scrollable = false,
    ) {
        DialogRow(
            title = stringResource(R.string.external_open_image),
            subtitle = imageLabel,
            leading = {
                PackageIcon(
                    packageName = imagePackage,
                    fallback = Icons.Default.Image,
                    contentDescription = null,
                )
            },
            onClick = onOpenImage,
        )
        DialogRow(
            title = stringResource(R.string.external_open_movie_link),
            subtitle = linkLabel,
            leading = {
                PackageIcon(
                    packageName = linkPackage,
                    fallback = Icons.Default.Language,
                    contentDescription = null,
                )
            },
            onClick = onOpenLink,
        )
    }
}
