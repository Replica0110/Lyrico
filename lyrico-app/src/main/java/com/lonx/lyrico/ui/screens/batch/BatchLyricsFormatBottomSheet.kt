package com.lonx.lyrico.ui.screens.batch

import androidx.compose.runtime.Composable
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine


@Composable
fun BatchLyricsFormatBottomSheet(
    batchLyricsFormatUiState: BatchLyricsFormatUiState,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
    onAbort: () -> Unit
) {
    if (LocalUiEngine.current == UiEngine.SALT) {
        BatchLyricsFormatSaltSheet(batchLyricsFormatUiState, onDismissRequest, onDismissFinished, onAbort)
    } else {
        BatchLyricsFormatMiuixSheet(batchLyricsFormatUiState, onDismissRequest, onDismissFinished, onAbort)
    }
}
