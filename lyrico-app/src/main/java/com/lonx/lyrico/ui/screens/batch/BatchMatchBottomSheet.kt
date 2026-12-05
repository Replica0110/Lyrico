package com.lonx.lyrico.ui.screens.batch

import androidx.compose.runtime.Composable
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine


@Composable
fun BatchMatchBottomSheet(
    uiState: BatchMatchUiState,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
    enableNestedScroll: Boolean = true,
    onAbort: () -> Unit
) {
    if (LocalUiEngine.current == UiEngine.SALT) {
        BatchMatchSaltSheet(uiState, onDismissRequest, onDismissFinished, enableNestedScroll, onAbort)
    } else {
        BatchMatchMiuixSheet(uiState, onDismissRequest, onDismissFinished, enableNestedScroll, onAbort)
    }
}
