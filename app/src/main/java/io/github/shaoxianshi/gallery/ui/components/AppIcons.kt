package io.github.shaoxianshi.gallery.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import io.github.shaoxianshi.gallery.core.data.events.MovieLinkTarget
import io.github.shaoxianshi.gallery.core.data.events.MovieLinks
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 打开单张照片时系统会交给哪个应用；没有默认应用（会弹系统选择器）时返回 null。 */
internal fun resolvePhotoViewerPackage(context: Context, photo: ScannedPhoto): String? {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(photo.uri, photo.mimeType.ifBlank { "*/*" })
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val resolved = runCatching {
        intent.resolveActivity(context.packageManager)
    }.getOrNull() ?: return null
    val pkg = resolved.packageName
    if (isSystemChooser(pkg, resolved.className)) return null
    return pkg.takeUnless { it == context.packageName }
}

/** 影片链接最终会打开哪个应用：优先已安装的 deep link App，否则退回默认浏览器。 */
internal fun resolveMovieAppPackage(
    context: Context,
    event: EventEntity,
    movieSite: String?,
    allowAdultSources: Boolean,
): String? {
    val target = MovieLinks.target(
        event = event,
        movieSite = movieSite,
        allowAdultSources = allowAdultSources,
    ) ?: return null
    return resolveLinkPackage(context, target)
}

internal fun resolveLinkPackage(context: Context, target: MovieLinkTarget): String? {
    val pm = context.packageManager
    val app = target.appLinks.firstOrNull { link ->
        Intent(Intent.ACTION_VIEW, link.uri.toUri())
            .setPackage(link.packageName)
            .resolveActivity(pm) != null
    }
    return app?.packageName ?: resolveBrowserPackage(context)
}

internal fun resolveBrowserPackage(context: Context): String? {
    val intent = Intent(Intent.ACTION_VIEW, "https://example.com".toUri())
    val resolved = runCatching { intent.resolveActivity(context.packageManager) }.getOrNull()
        ?: return null
    val pkg = resolved.packageName
    if (isSystemChooser(pkg, resolved.className)) return null
    return pkg.takeUnless { it == context.packageName }
}

/** 「在文件管理器中打开」固定优先交给系统 DocumentsUI，与 SafFolders 保持一致。 */
internal fun resolveFolderPackage(context: Context): String? {
    return runCatching {
        context.packageManager.getPackageInfo("com.android.documentsui", 0)
        "com.android.documentsui"
    }.getOrNull()
}

/** 应用显示名，用作弹窗行的副标题；取不到就不显示副标题。 */
internal fun appLabel(context: Context, packageName: String?): String? {
    if (packageName.isNullOrBlank()) return null
    return runCatching {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    }.getOrNull()
}

private fun isSystemChooser(packageName: String?, activityName: String?): Boolean {
    val pkg = packageName.orEmpty()
    return pkg == "android" ||
        pkg.contains("intentresolver", ignoreCase = true) ||
        activityName?.contains("ResolverActivity", ignoreCase = true) == true
}

/**
 * 外部应用的真实图标。Android 的包可见性由 Manifest 的 `<queries>` 提供；
 * 取不到（或没有默认应用）时退回调用方给的 Material 图标。
 */
@Composable
internal fun PackageIcon(
    packageName: String?,
    fallback: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val bitmap = rememberPackageIcon(packageName)
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            // 部分国产应用的 launcher icon 是方形直角（例如高德），
            // 统一裁一圈圆角，和系统自适应图标放在一起更协调。
            modifier = modifier
                .size(24.dp)
                .clip(RoundedCornerShape(percent = 25)),
        )
    } else {
        Icon(
            imageVector = fallback,
            contentDescription = contentDescription,
            modifier = modifier.size(24.dp),
        )
    }
}

private val packageIconCache = ConcurrentHashMap<String, ImageBitmap>()
private val missingPackageIcons = ConcurrentHashMap.newKeySet<String>()

private suspend fun loadPackageIcon(context: Context, packageName: String): ImageBitmap? {
    packageIconCache[packageName]?.let { return it }
    if (missingPackageIcons.contains(packageName)) return null
    val icon = withContext(Dispatchers.IO) {
        runCatching {
            context.packageManager
                .getApplicationIcon(packageName)
                .toBitmap(width = 96, height = 96, config = Bitmap.Config.ARGB_8888)
                .asImageBitmap()
        }.getOrNull()
    }
    if (icon != null) {
        packageIconCache[packageName] = icon
    } else {
        missingPackageIcons.add(packageName)
    }
    return icon
}

/**
 * 提前解码当前页面可能用到的外部应用图标。
 *
 * 顶栏在日历 / 相册 / 地点等视图之间切换时，外部打开按钮会换成不同的应用图标；
 * 提前缓存后切换时能直接命中缓存，不会先闪回 Material 占位图标。
 */
@Composable
internal fun PreloadPackageIcons(packages: Collection<String?>) {
    val context = LocalContext.current
    val keys = packages
        .filterNotNull()
        .filter { it.isNotBlank() }
        .distinct()
        .sorted()
    LaunchedEffect(keys) {
        keys.forEach { packageName ->
            if (!packageIconCache.containsKey(packageName) && !missingPackageIcons.contains(packageName)) {
                loadPackageIcon(context, packageName)
            }
        }
    }
}

@Composable
internal fun rememberPackageIcon(packageName: String?): ImageBitmap? {
    val context = LocalContext.current
    val key = packageName?.takeIf { it.isNotBlank() }
    var bitmap by remember(key) {
        mutableStateOf(key?.let { packageIconCache[it] })
    }
    LaunchedEffect(key) {
        if (key == null) {
            bitmap = null
            return@LaunchedEffect
        }
        if (bitmap == null) {
            bitmap = loadPackageIcon(context, key)
        }
    }
    return bitmap
}
