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
internal fun BatchMatchMiuixSheet(
    uiState: BatchMatchUiState,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
    enableNestedScroll: Boolean,
    onAbort: () -> Unit
) {
    val show = uiState.isRunning || uiState.batchProgress != null
    val state by rememberUpdatedState(rememberSheetValue(show, uiState))
    val action by rememberUpdatedState(if (uiState.isRunning) onAbort else onDismissRequest)
    ActionBottomSheet(
        show = show,
        title = stringResource(R.string.batch_matching_title),
        enableNestedScroll = enableNestedScroll,
        groupContent = true,
        scrollContent = false,
        allowDismiss = !uiState.isRunning,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        content = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(LocalSheetHeaderPadding.current)) {
                Column(Modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.batchProgress?.let { (current, total) ->
                        val progress = if (total > 0) current.toFloat() / total.toFloat() else 0f
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (state.isRunning) stringResource(R.string.batch_edit_processing)
                                else stringResource(R.string.batch_matching_total_time, state.batchTimeMillis / 1000.0),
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
                    Text(stringResource(R.string.batch_matching_success, state.successCount), style = MiuixTheme.textStyles.main)
                    Text(stringResource(R.string.batch_matching_skipped, state.skippedCount), style = MiuixTheme.textStyles.main)
                    Text(stringResource(R.string.batch_matching_failure, state.failureCount), style = MiuixTheme.textStyles.main)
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
