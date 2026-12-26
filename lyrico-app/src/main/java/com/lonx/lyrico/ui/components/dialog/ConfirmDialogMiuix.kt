package com.lonx.lyrico.ui.components.dialog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.TextButton

private data class ConfirmationText(val title: String?, val summary: String?)

@Composable
internal fun MiuixConfirmDialog(
    show: Boolean,
    title: String? = null,
    summary: String? = null,
    content: @Composable (() -> Unit)? = null,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit = {},
    onConfirm: () -> Unit,
    cancelText: String = stringResource(R.string.cancel),
    confirmText: String = stringResource(R.string.confirm),
    confirmEnabled: Boolean = true,
    dismissOnConfirm: Boolean = true,
) {
    val text = if (show) ConfirmationText(title, summary) else null
    // 文案更新时保留当前对话框，退场期间继续显示最后一次可见的标题和摘要。
    DialogWithValue(text, contentKey = { Unit }) { displayed, visible, finish ->
        MiuixDialog(
            show = visible,
            title = displayed.title,
            summary = displayed.summary,
            onDismissRequest = onDismissRequest,
            onDismissFinished = {
                finish()
                onDismissFinished()
            },
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content?.let {
                    content()
                    Spacer(modifier = Modifier.height(12.dp))
                }
                Row {
                    TextButton(
                        text = cancelText,
                        onClick = { if (visible) onDismissRequest() },
                        modifier = Modifier.weight(1f),
                    )

                    Spacer(modifier = Modifier.width(20.dp))

                    TextButton(
                        text = confirmText,
                        enabled = confirmEnabled,
                        onClick = {
                            if (visible) {
                                onConfirm()
                                if (dismissOnConfirm) onDismissRequest()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        }
    }
}
