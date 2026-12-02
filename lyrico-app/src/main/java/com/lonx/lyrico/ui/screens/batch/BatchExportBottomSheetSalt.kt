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
internal fun BatchExportSaltSheet(
    state: BatchExportUiState,
    title: String,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
    onAbort: () -> Unit
) {
    ActionBottomSheet(
        saltFooter = {
            SheetProgressAction(running = state.isRunning, onAbort = onAbort, onClose = onDismissRequest)
        },
        show = state.showProgressDialog,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        allowDismiss = !state.isRunning,
        title = title,
        groupContent = true,
        scrollContent = false,
        content = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 12.dp),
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
                            text = if (state.isRunning) stringResource(R.string.batch_export_running)
                            else stringResource(R.string.batch_replay_gain_total_time, state.totalTimeMillis / 1000.0),
                            style = SaltTheme.textStyles.sub,
                            color = SaltTheme.colors.subText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "$current / $total",
                            style = SaltTheme.textStyles.main,
                            color = SaltTheme.colors.text,
                            textAlign = TextAlign.End
                        )
                    }
                    AppLinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth())
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.batch_replay_gain_success, state.successCount), style = SaltTheme.textStyles.main, color = SaltTheme.colors.text)
                    Text(stringResource(R.string.batch_replay_gain_skipped, state.skippedCount), style = SaltTheme.textStyles.main, color = SaltTheme.colors.text)
                    Text(stringResource(R.string.batch_replay_gain_failure, state.failureCount), style = SaltTheme.textStyles.main, color = SaltTheme.colors.text)
                }
            }
        }
    )
}
