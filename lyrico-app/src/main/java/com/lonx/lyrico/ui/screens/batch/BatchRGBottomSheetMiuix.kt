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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.progress.AppLinearProgressIndicator
import com.lonx.lyrico.ui.components.sheet.ActionBottomSheet
import com.lonx.lyrico.ui.components.sheet.LocalSheetHeaderPadding
import com.lonx.lyrico.ui.components.sheet.rememberSheetValue
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun BatchRGMiuixSheet(
    uiState: BatchReplayGainUiState,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
    onAbort: () -> Unit
) {
    val show = uiState.showProgressDialog
    val state by rememberUpdatedState(rememberSheetValue(show, uiState))
    val action by rememberUpdatedState(if (uiState.isRunning) onAbort else onDismissRequest)
    ActionBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        allowDismiss = !uiState.isRunning,
        title = stringResource(R.string.action_batch_replay_gain),
        groupContent = true,
        scrollContent = false,
        content = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(LocalSheetHeaderPadding.current)) {
                Column(Modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.progress?.let { (current, total) ->
                        val progress = if (total > 0) current.toFloat() / total.toFloat() else 0f
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (state.isRunning) stringResource(R.string.batch_edit_processing)
                                else stringResource(R.string.batch_replay_gain_total_time, state.totalTimeMillis / 1000.0),
                                style = MiuixTheme.textStyles.subtitle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("$current / $total", style = MiuixTheme.textStyles.main, textAlign = TextAlign.End)
                        }
                        AppLinearProgressIndicator(progress, Modifier.fillMaxWidth())
                        if (state.isRunning && state.fileProgressMap.isNotEmpty()) {
                            Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                state.fileProgressMap.forEach { (fileName, fileProgress) ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(fileName, style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceContainer, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        Spacer(Modifier.width(8.dp))
                                        Text("${(fileProgress * 100).toInt()}%", style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceContainer)
                                    }
                                    AppLinearProgressIndicator(fileProgress, Modifier.fillMaxWidth())
                                }
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.batch_replay_gain_success, state.successCount), style = MiuixTheme.textStyles.main)
                    Text(stringResource(R.string.batch_replay_gain_skipped, state.skippedCount), style = MiuixTheme.textStyles.main)
                    Text(stringResource(R.string.batch_replay_gain_failure, state.failureCount), style = MiuixTheme.textStyles.main)
                }
            }
        },
        footer = {
            TextButton(
                text = stringResource(if (state.isRunning) R.string.action_abort else R.string.action_close),
                onClick = { action() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColorsPrimary()
            )
        }
    )
}
