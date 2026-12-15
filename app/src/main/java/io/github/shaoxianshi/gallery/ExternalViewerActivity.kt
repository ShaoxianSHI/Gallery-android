package io.github.shaoxianshi.gallery

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.shaoxianshi.gallery.core.data.settings.AppSettings
import io.github.shaoxianshi.gallery.core.data.settings.ThemeStyle
import io.github.shaoxianshi.gallery.ui.screens.ExternalViewerScreen
import io.github.shaoxianshi.gallery.ui.theme.GalleryTheme

/**
 * 从文件管理器、系统相册或别的应用「打开图片/视频」时的独立查看器。
 *
 * 不依赖 Gallery 自己的库：只接收 Intent 带来的 content/file URI，
 * 也不要求先配置过 SAF 库。
 */
class ExternalViewerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val target = resolveTarget(intent)
        if (target == null) {
            finish()
            return
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            var themeStyle by remember { mutableStateOf(ThemeStyle.Default) }
            LaunchedEffect(Unit) {
                themeStyle = AppSettings.loadThemeStyle(applicationContext)
            }
            GalleryTheme(style = themeStyle) {
                ExternalViewerScreen(
                    uri = target.first,
                    mimeType = target.second,
                    onClose = ::finish,
                )
            }
        }
    }

    private fun resolveTarget(intent: Intent?): Pair<Uri, String>? {
        intent ?: return null
        val uri = when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> streamExtra(intent)
            else -> null
        } ?: return null
        val type = intent.type
            ?.takeIf { it.startsWith("image/") || it.startsWith("video/") }
            ?: contentResolver.getType(uri)
            ?: uri.lastPathSegment?.substringAfterLast('.', "")?.let(::mimeForExtension)
            ?: return null
        if (!type.startsWith("image/") && !type.startsWith("video/")) return null
        return uri to type
    }

    @Suppress("DEPRECATION")
    private fun streamExtra(intent: Intent): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
    }

    private fun mimeForExtension(extension: String): String? = when (extension.lowercase()) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "heic", "heif" -> "image/heic"
        "gif" -> "image/gif"
        "bmp" -> "image/bmp"
        "mp4" -> "video/mp4"
        "webm" -> "video/webm"
        "mkv" -> "video/x-matroska"
        "3gp" -> "video/3gpp"
        "mov" -> "video/quicktime"
        else -> null
    }
}
