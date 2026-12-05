package com.lonx.lyrico.ui.screens.batch

import androidx.compose.runtime.Composable
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine


@Composable
fun BatchRGBottomSheet(
    batchReplayGainUiState: BatchReplayGainUiState,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
    onAbort: () -> Unit
) {
    if (LocalUiEngine.current == UiEngine.SALT) {
        BatchRGSaltSheet(batchReplayGainUiState, onDismissRequest, onDismissFinished, onAbort)
    } else {
        BatchRGMiuixSheet(batchReplayGainUiState, onDismissRequest, onDismissFinished, onAbort)
    }
}
