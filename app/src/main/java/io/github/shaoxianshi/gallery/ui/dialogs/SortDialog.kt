package io.github.shaoxianshi.gallery.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_sort)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = stringResource(R.string.sort_direction),
                    style = MaterialTheme.typography.labelLarge,
                )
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
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                PhotoSort.entries.forEach { mode ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = mode == sortMode,
                            onClick = { onSelectSort(mode) },
                        )
                        Text(stringResource(mode.label))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_close))
            }
        },
    )
}
