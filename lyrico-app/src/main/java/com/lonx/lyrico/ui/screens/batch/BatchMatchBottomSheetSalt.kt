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
import com.lonx.lyrico.ui.components.progress.AppLinearProgressIndicator
import com.lonx.lyrico.ui.components.sheet.ActionBottomSheet
import com.lonx.lyrico.ui.components.sheet.SheetProgressAction
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text


@Composable
internal fun BatchMatchSaltSheet(
    state: BatchMatchUiState,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
    enableNestedScroll: Boolean,
    onAbort: () -> Unit
) {
    ActionBottomSheet(
        saltFooter = { SheetProgressAction(state.isRunning, onAbort, onDismissRequest) },
        show = state.isRunning || state.batchProgress != null,
        title = stringResource(R.string.batch_matching_title),
        enableNestedScroll = enableNestedScroll,
        groupContent = true,
        scrollContent = false,
        allowDismiss = !state.isRunning,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        content = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                Column(Modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.batchProgress?.let { (current, total) ->
                        val progress = if (total > 0) current.toFloat() / total.toFloat() else 0f
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (state.isRunning) stringResource(R.string.batch_edit_processing)
                                else stringResource(R.string.batch_matching_total_time, state.batchTimeMillis / 1000.0),
                                style = SaltTheme.textStyles.sub,
                                color = SaltTheme.colors.subText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("$current / $total", style = SaltTheme.textStyles.main, color = SaltTheme.colors.text, textAlign = TextAlign.End)
                        }
                        AppLinearProgressIndicator(progress, Modifier.fillMaxWidth())
                        if (state.isRunning && state.fileProgressMap.isNotEmpty()) {
                            Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                state.fileProgressMap.forEach { (fileName, fileProgress) ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(fileName, style = SaltTheme.textStyles.sub, color = SaltTheme.colors.subText, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        Spacer(Modifier.width(8.dp))
                                        Text("${(fileProgress * 100).toInt()}%", style = SaltTheme.textStyles.sub, color = SaltTheme.colors.subText)
                                    }
                                    AppLinearProgressIndicator(fileProgress, Modifier.fillMaxWidth())
                                }
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.batch_matching_success, state.successCount), style = SaltTheme.textStyles.main, color = SaltTheme.colors.text)
                    Text(stringResource(R.string.batch_matching_skipped, state.skippedCount), style = SaltTheme.textStyles.main, color = SaltTheme.colors.text)
                    Text(stringResource(R.string.batch_matching_failure, state.failureCount), style = SaltTheme.textStyles.main, color = SaltTheme.colors.text)
                }
            }
        }
    )
}
