package com.lonx.lyrico.ui.screens.album

import androidx.compose.runtime.Composable
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine


@Composable
fun AlbumReplayGainProgressBottomSheet(
    uiState: AlbumActionsUiState,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
    onAbort: () -> Unit
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> AlbumReplayGainProgressBottomSheetSalt(
            uiState = uiState,
            onDismissRequest = onDismissRequest,
            onDismissFinished = onDismissFinished,
            onAbort = onAbort,
        )

        UiEngine.MIUIX -> AlbumReplayGainProgressBottomSheetMiuix(
            uiState = uiState,
            onDismissRequest = onDismissRequest,
            onDismissFinished = onDismissFinished,
            onAbort = onAbort,
        )
    }
}
