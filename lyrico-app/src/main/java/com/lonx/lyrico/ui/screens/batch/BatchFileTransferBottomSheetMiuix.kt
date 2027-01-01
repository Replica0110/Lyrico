package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.dialog.MiuixDialogButton
import com.lonx.lyrico.ui.components.progress.AppLinearProgressIndicator
import com.lonx.lyrico.ui.components.sheet.ActionBottomSheet
import com.lonx.lyrico.ui.components.sheet.rememberSheetValue
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun BatchFileTransferMiuixSheet(
    uiState: BatchFileTransferUiState,
    title: String,
    onDismissRequest: () -> Unit,
    onAbort: () -> Unit
) {
    val show = uiState.showProgressDialog
    val state = rememberSheetValue(show, uiState)
    val action = if (uiState.isRunning) onAbort else onDismissRequest
    ActionBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        allowDismiss = !uiState.isRunning,
        title = title,
        groupContent = true,
        scrollContent = false,
        content = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            ) {
                Column(
                    modifier = Modifier.padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.progress?.let { (current, total) ->
                        val progress = if (total > 0) current.toFloat() / total.toFloat() else 0f
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = state.progressLabel(),
                                style = MiuixTheme.textStyles.subtitle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "$current / $total",
                                style = MiuixTheme.textStyles.main,
                                textAlign = TextAlign.End
                            )
                        }
                        AppLinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth())
                    }
                }
                state.taskError?.let { Text(it, style = MiuixTheme.textStyles.main) }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.batch_replay_gain_success, state.successCount), style = MiuixTheme.textStyles.main)
                    Text(stringResource(R.string.batch_replay_gain_skipped, state.skippedCount), style = MiuixTheme.textStyles.main)
                    Text(stringResource(R.string.batch_replay_gain_failure, state.failureCount), style = MiuixTheme.textStyles.main)
                }
            }
        },
        footer = {
            MiuixDialogButton(
                text = stringResource(if (state.isRunning) R.string.action_abort else R.string.action_close),
                onClick = action,
                modifier = Modifier.fillMaxWidth(),
                primary = true,
            )
        }
    )
}
