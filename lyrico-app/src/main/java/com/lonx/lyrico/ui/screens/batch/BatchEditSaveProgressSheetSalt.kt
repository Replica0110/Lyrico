package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.progress.AppLinearProgressIndicator
import com.lonx.lyrico.ui.components.sheet.SheetProgressAction
import com.lonx.lyrico.ui.components.sheet.SheetStatisticsRow
import com.lonx.lyrico.ui.components.sheet.SaltBottomSheet
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text


@Composable
internal fun BatchEditSaveSaltSheet(
    state: BatchEditUiState,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onAbort: () -> Unit,
    onClose: () -> Unit
) {
    SaltBottomSheet(
        show = state.saveProgressBottomSheet,
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
        allowDismiss = !state.isSaving,
        title = stringResource(R.string.batch_edit_title),
        groupContent = true,
        scrollContent = true,
        footer = {
            SheetProgressAction(
                state.isSaving, onAbort, onClose,
                label = stringResource(if (state.isSaving) R.string.action_abort else R.string.confirm)
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                if (state.isSaving) state.currentFile.ifEmpty { stringResource(R.string.batch_edit_processing) }
                else stringResource(R.string.batch_matching_total_time, state.saveTimeMillis / 1000.0),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text("${state.saveProgress} / ${state.saveTotal}", style = SaltTheme.textStyles.sub, color = SaltTheme.colors.subText)
            AppLinearProgressIndicator(
                if (state.saveTotal > 0) state.saveProgress.toFloat() / state.saveTotal else 0f,
                Modifier.fillMaxWidth()
            )
            SheetStatisticsRow {
                Text(stringResource(R.string.batch_matching_success, state.successCount))
                Text(stringResource(R.string.batch_replay_gain_skipped, state.skippedCount))
                Text(stringResource(R.string.batch_matching_failure, state.failureCount))
            }
        }
    }
}
