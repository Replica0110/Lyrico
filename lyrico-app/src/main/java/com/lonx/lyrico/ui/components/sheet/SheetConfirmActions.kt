package com.lonx.lyrico.ui.components.sheet

import androidx.compose.runtime.Composable
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.sheet.SaltSheetActions
import com.lonx.lyrico.ui.theme.LocalUiEngine

/** Shared confirm/cancel semantics, rendered with each engine's own buttons. */
@Composable
internal fun SheetConfirmActions(
    cancelText: String,
    confirmText: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    confirmEnabled: Boolean = true,
    cancelEnabled: Boolean = true,
) {
    if (LocalUiEngine.current == UiEngine.SALT) {
        SaltSheetActions(cancelText, confirmText, onCancel, onConfirm, confirmEnabled, cancelEnabled)
        return
    }
    SheetConfirmActionsMiuix(cancelText, confirmText, onCancel, onConfirm, confirmEnabled, cancelEnabled)
}
