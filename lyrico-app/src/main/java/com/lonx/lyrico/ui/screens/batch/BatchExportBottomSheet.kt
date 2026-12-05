package com.lonx.lyrico.ui.screens.batch

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.batch.BatchTaskType
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine


@Composable
fun BatchExportBottomSheet(
    batchExportUiState: BatchExportUiState,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
    onAbort: () -> Unit
) {
    val title = when (batchExportUiState.taskType) {
        BatchTaskType.EXPORT_COVER -> stringResource(R.string.action_batch_export_cover)
        else -> stringResource(R.string.action_batch_export_lyrics)
    }
    if (LocalUiEngine.current == UiEngine.SALT) {
        BatchExportSaltSheet(batchExportUiState, title, onDismissRequest, onDismissFinished, onAbort)
    } else {
        BatchExportMiuixSheet(batchExportUiState, title, onDismissRequest, onDismissFinished, onAbort)
    }
}
