package com.lonx.lyrico.ui.screens.settings.editing

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.DialogWithValue
import com.lonx.lyrico.ui.theme.LocalUiEngine

@Composable
internal fun CleanupRuleInputDialog(
    show: Boolean,
    title: String,
    initialValue: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Boolean,
) {
    DialogWithValue(initialValue.takeIf { show }) { initial, visible, finish ->
        val inputState = remember { TextFieldState(initial) }
        var invalid by remember { mutableStateOf(false) }
        val error = if (invalid) stringResource(R.string.invalid_or_duplicate_rule) else null
        val save = {
            if (visible) {
                if (onSave(inputState.text.toString())) onDismiss() else invalid = true
            }
        }
        if (LocalUiEngine.current == UiEngine.SALT) {
            CleanupRuleInputDialogSalt(visible, title, inputState, error, onDismiss, finish, save)
        } else {
            CleanupRuleInputDialogMiuix(visible, title, inputState, error, onDismiss, finish, save)
        }
    }
}
