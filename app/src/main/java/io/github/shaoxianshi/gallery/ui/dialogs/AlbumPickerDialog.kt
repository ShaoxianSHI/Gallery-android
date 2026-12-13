package io.github.shaoxianshi.gallery.ui.dialogs

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.shaoxianshi.gallery.R

/** 复制/移动照片时选择目标相册。照片页、日历页和大图共用。 */
@Composable
internal fun AlbumPickerDialog(
    title: String,
    albumOptions: List<String>,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    GalleryAlertDialog(
        onDismissRequest = onDismiss,
        title = title,
    ) {
        albumOptions.forEach { folder ->
            DialogRow(
                title = folder.ifBlank { stringResource(R.string.folders_root) },
                leading = {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                onClick = { onPick(folder) },
            )
        }
    }
}
