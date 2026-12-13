package io.github.shaoxianshi.gallery.ui.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.shaoxianshi.gallery.R

/**
 * 全项目统一的弹窗骨架。
 *
 * 与编辑事件窗口保持同一套排版：标题用 `headlineSmall`，正文默认 `bodyLarge`，
 * 内容左对齐、字段之间 10dp，超过一屏时整块滚动。不要再用 AlertDialog 的默认
 * `bodyMedium` 小字，也不要把每一行做成居中的 TextButton。
 */
@Composable
internal fun GalleryAlertDialog(
    onDismissRequest: () -> Unit,
    titleContent: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit = {},
    dismissButton: (@Composable () -> Unit)? = {
        DialogCancelButton(onClick = onDismissRequest)
    },
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = titleContent,
        text = {
            ProvideTextStyle(
                MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Start),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .then(
                            if (scrollable) {
                                Modifier.verticalScroll(rememberScrollState())
                            } else {
                                Modifier
                            },
                        ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = content,
                )
            }
        },
        confirmButton = confirmButton,
        dismissButton = dismissButton,
    )
}

@Composable
internal fun GalleryAlertDialog(
    onDismissRequest: () -> Unit,
    title: String,
    confirmButton: @Composable () -> Unit = {},
    dismissButton: (@Composable () -> Unit)? = {
        DialogCancelButton(onClick = onDismissRequest)
    },
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    GalleryAlertDialog(
        onDismissRequest = onDismissRequest,
        titleContent = { GalleryDialogTitle(title) },
        confirmButton = confirmButton,
        dismissButton = dismissButton,
        scrollable = scrollable,
        content = content,
    )
}

@Composable
internal fun GalleryDialogTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        textAlign = TextAlign.Start,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** 弹窗里的分组标题（排序方向、选择事件类型等），与事件编辑器的字段标题同档。 */
@Composable
internal fun DialogSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        textAlign = TextAlign.Start,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun DialogHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Start,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun DialogDivider() {
    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
}

/**
 * 左对齐的列表行：图标、标题、可选副标题、可选尾部控件。
 * 相册选择、外部打开、事件选择等弹窗共用，避免把每一行做成居中的 TextButton。
 */
@Composable
internal fun DialogRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            Box(
                modifier = Modifier.size(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                leading()
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Start,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Start,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
internal fun DialogCancelButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text(stringResource(R.string.cancel))
    }
}

@Composable
internal fun DialogCloseButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text(stringResource(R.string.settings_close))
    }
}

/** 单选行：RadioButton 自带 48dp 触控区，不能塞进 [DialogRow] 的 24dp 图标位。 */
@Composable
internal fun DialogRadioRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Start,
            modifier = Modifier.weight(1f),
        )
    }
}
