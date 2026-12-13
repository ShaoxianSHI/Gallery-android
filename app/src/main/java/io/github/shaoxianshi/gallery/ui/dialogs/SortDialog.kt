package io.github.shaoxianshi.gallery.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.ui.gallery.PhotoSort

/** 照片页和抽屉共用的排序对话框：字段 + 当前分组模式的升序/降序。 */
@Composable
internal fun SortDialog(
    sortMode: PhotoSort,
    descending: Boolean,
    onSelectSort: (PhotoSort) -> Unit,
    onDescendingChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    GalleryAlertDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.settings_sort),
        confirmButton = { DialogCloseButton(onClick = onDismiss) },
        dismissButton = null,
    ) {
        DialogSectionLabel(stringResource(R.string.sort_direction))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !descending,
                onClick = { onDescendingChange(false) },
                label = { Text(stringResource(R.string.sort_ascending)) },
            )
            FilterChip(
                selected = descending,
                onClick = { onDescendingChange(true) },
                label = { Text(stringResource(R.string.sort_descending)) },
            )
        }
        DialogDivider()
        PhotoSort.entries.forEach { mode ->
            DialogRadioRow(
                title = stringResource(mode.label),
                selected = mode == sortMode,
                onClick = { onSelectSort(mode) },
            )
        }
    }
}
