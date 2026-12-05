package com.lonx.lyrico.ui.screens.batch

import androidx.compose.runtime.Composable
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine


@Composable
internal fun BatchEditSaveProgressSheet(
    state: BatchEditUiState,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onAbort: () -> Unit,
    onClose: () -> Unit
) {
    if (LocalUiEngine.current == UiEngine.SALT) {
        BatchEditSaveSaltSheet(state, onDismiss, onDismissFinished, onAbort, onClose)
    } else {
        BatchEditSaveMiuixSheet(state, onDismiss, onDismissFinished, onAbort, onClose)
    }
}
