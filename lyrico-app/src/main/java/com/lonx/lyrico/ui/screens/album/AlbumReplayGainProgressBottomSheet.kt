package com.lonx.lyrico.ui.screens.album

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.progress.AppLinearProgressIndicator
import com.lonx.lyrico.ui.components.sheet.ActionBottomSheet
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
