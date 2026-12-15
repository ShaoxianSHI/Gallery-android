package io.github.shaoxianshi.gallery.ui.dialogs

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.data.settings.NavigationConfig
import io.github.shaoxianshi.gallery.core.data.settings.ThemeStyle
import io.github.shaoxianshi.gallery.ui.screens.SettingsScreen

@Composable
internal fun SettingsOverlay(
    libraryUri: String,
    libraryName: String,
    themeStyle: ThemeStyle,
    onThemeStyleChange: (ThemeStyle) -> Unit,
    config: NavigationConfig,
    onConfigChange: (NavigationConfig) -> Unit,
    onPick: () -> Unit,
    onClearLibrary: () -> Unit,
    onRescan: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(modifier = Modifier.fillMaxSize()) {
            SettingsScreen(
                libraryUri = libraryUri,
                libraryName = libraryName,
                themeStyle = themeStyle,
                onThemeStyleChange = onThemeStyleChange,
                config = config,
                onConfigChange = onConfigChange,
                onPick = onPick,
                onClearLibrary = onClearLibrary,
                onRescan = onRescan,
                onClose = onDismiss,
            )
        }
    }
}

@Composable
internal fun DeleteConfirmDialog(
    photoCount: Int,
    usesTrash: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    GalleryAlertDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.delete_confirm_title_count, photoCount),
        scrollable = false,
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.delete_confirm_action))
            }
        },
    ) {
        Text(
            text = stringResource(
                if (usesTrash) {
                    R.string.delete_confirm_trash_text
                } else {
                    R.string.delete_confirm_permanent_text
                },
                photoCount,
            ),
            style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
        )
    }
}
