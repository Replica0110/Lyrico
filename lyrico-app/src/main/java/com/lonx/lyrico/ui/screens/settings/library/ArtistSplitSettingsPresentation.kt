package com.lonx.lyrico.ui.screens.settings.library

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.DialogWithValue
import com.lonx.lyrico.ui.theme.LocalUiEngine

internal data class ArtistSplitChipItem(val id: String, val text: String, val isBuiltin: Boolean)

internal sealed interface PendingRuleDelete {
    val id: String
    val label: String

    data class Separator(override val id: String, override val label: String, val isBuiltin: Boolean) : PendingRuleDelete
    data class NoSplitArtist(override val id: String, override val label: String) : PendingRuleDelete
}

@Composable
internal fun ArtistSplitRuleDialog(
    show: Boolean,
    title: String,
    initialValue: String,
    hint: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    DialogWithValue(initialValue.takeIf { show }) { initial, visible, finish ->
        val inputState = remember { TextFieldState(initial) }
        val save = { if (visible) onSave(inputState.text.toString()) }
        if (LocalUiEngine.current == UiEngine.SALT) {
            ArtistSplitRuleDialogSalt(visible, title, inputState, hint, onDismiss, finish, save, onDelete)
        } else {
            ArtistSplitRuleDialogMiuix(visible, title, inputState, hint, onDismiss, finish, save, onDelete)
        }
    }
}
