package com.lonx.lyrico.ui.screens.batch

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.batch.BatchTaskStatus
import com.lonx.lyrico.data.batch.BatchTaskType
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine


@Composable
internal fun BatchFileTransferBottomSheet(
    state: BatchFileTransferUiState,
    onDismissRequest: () -> Unit,
    onAbort: () -> Unit
) {
    val title = stringResource(state.taskType.labelRes)
    if (LocalUiEngine.current == UiEngine.SALT) {
        BatchFileTransferSaltSheet(state, title, onDismissRequest, onAbort)
    } else {
        BatchFileTransferMiuixSheet(state, title, onDismissRequest, onAbort)
    }
}

@Composable
internal fun BatchFileTransferUiState.progressLabel(): String = when {
    isRunning -> stringResource(
        if (taskType == BatchTaskType.IMPORT_LYRICS) R.string.batch_import_running else R.string.batch_export_running
    )
    taskStatus == BatchTaskStatus.FAILED -> stringResource(R.string.batch_task_status_failed)
    taskStatus == BatchTaskStatus.CANCELLED -> stringResource(R.string.batch_task_status_cancelled)
    else -> stringResource(R.string.batch_replay_gain_total_time, totalTimeMillis / 1000.0)
}
