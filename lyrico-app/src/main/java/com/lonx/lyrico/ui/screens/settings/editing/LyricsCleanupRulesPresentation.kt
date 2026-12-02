package com.lonx.lyrico.ui.screens.settings.editing

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine

@Composable
internal fun CleanupRuleInputDialog(
    show: Boolean,
    title: String,
    initialValue: String,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val inputState = remember(show, initialValue) { TextFieldState(initialValue) }
    val text = inputState.text.toString()
    if (LocalUiEngine.current == UiEngine.SALT) {
        CleanupRuleInputDialogSalt(show, title, inputState, text, errorMessage, onDismiss, onSave)
    } else {
        CleanupRuleInputDialogMiuix(show, title, inputState, text, errorMessage, onDismiss, onSave)
    }
}
