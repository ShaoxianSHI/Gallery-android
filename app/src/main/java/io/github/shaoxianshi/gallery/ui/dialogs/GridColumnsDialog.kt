package io.github.shaoxianshi.gallery.ui.dialogs

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shaoxianshi.gallery.R

/** 照片网格列数：默认 2..6，分组卡片用 2..4。 */
@Composable
fun GridColumnsDialog(
    columns: Int,
    onColumnsChange: (Int) -> Unit,
    onDismiss: () -> Unit,
    range: IntRange = 2..6,
    @StringRes titleRes: Int = R.string.action_grid_columns,
) {
    GalleryAlertDialog(
        onDismissRequest = onDismiss,
        title = stringResource(titleRes),
        scrollable = false,
        confirmButton = { DialogCloseButton(onClick = onDismiss) },
        dismissButton = null,
    ) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            range.forEach { value ->
                FilterChip(
                    selected = columns == value,
                    onClick = { onColumnsChange(value) },
                    label = { Text(value.toString()) },
                )
            }
        }
    }
}
