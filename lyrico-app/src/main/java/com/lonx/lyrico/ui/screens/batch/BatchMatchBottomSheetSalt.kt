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
import com.lonx.lyrico.ui.components.sheet.rememberSheetValue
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
    val show = state.isRunning || state.batchProgress != null
    ActionBottomSheet(
        saltFooter = { SheetProgressAction(state.isRunning, onAbort, onDismissRequest) },
        show = show,
        title = stringResource(R.string.batch_matching_title),
        enableNestedScroll = enableNestedScroll,
        groupContent = true,
        scrollContent = false,
        allowDismiss = !state.isRunning,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        content = {
            val display = rememberSheetValue(show, state)
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                Column(Modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    display.batchProgress?.let { (current, total) ->
                        val progress = if (total > 0) current.toFloat() / total.toFloat() else 0f
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (display.isRunning) stringResource(R.string.batch_edit_processing)
                                else stringResource(R.string.batch_matching_total_time, display.batchTimeMillis / 1000.0),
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
                        if (display.isRunning && display.fileProgressMap.isNotEmpty()) {
                            Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                display.fileProgressMap.forEach { (fileName, fileProgress) ->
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
                    Text(stringResource(R.string.batch_matching_success, display.successCount), style = SaltTheme.textStyles.main, color = SaltTheme.colors.text)
                    Text(stringResource(R.string.batch_matching_skipped, display.skippedCount), style = SaltTheme.textStyles.main, color = SaltTheme.colors.text)
                    Text(stringResource(R.string.batch_matching_failure, display.failureCount), style = SaltTheme.textStyles.main, color = SaltTheme.colors.text)
                }
            }
        }
    )
}
