package io.github.shaoxianshi.gallery.ui.dialogs

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.shaoxianshi.gallery.R
import kotlin.math.roundToInt

/** 照片网格列数：2..6。 */
@Composable
fun GridColumnsDialog(
    columns: Int,
    onColumnsChange: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.action_grid_columns)) },
        text = {
            Column {
                Text(columns.toString())
                Slider(
                    value = columns.toFloat(),
                    onValueChange = { onColumnsChange(it.roundToInt()) },
                    valueRange = 2f..6f,
                    steps = 3,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_close))
            }
        },
    )
}
