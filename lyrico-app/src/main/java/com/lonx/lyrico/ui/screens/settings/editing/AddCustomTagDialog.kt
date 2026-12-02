package com.lonx.lyrico.ui.screens.settings.editing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.ChipGrid
import com.lonx.lyrico.ui.components.ManagedChip
import com.lonx.lyrico.ui.components.input.SaltTextInput
import com.lonx.lyrico.ui.screens.settings.CustomTagKeyError
import com.lonx.lyrico.ui.theme.LocalUiEngine


@Composable
internal fun AddCustomTagDialog(
    show: Boolean,
    availableKeys: List<String>,
    error: CustomTagKeyError?,
    onClearInputError: () -> Unit,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onConfirm: (String, String) -> Unit,
    editingKey: String? = null,
    initialName: String = "",
) {
    val inputState = remember { TextFieldState("") }
    val nameState = remember { TextFieldState("") }
    LaunchedEffect(show, editingKey) {
        if (show) {
            inputState.setTextAndPlaceCursorAtEnd(editingKey.orEmpty())
            nameState.setTextAndPlaceCursorAtEnd(initialName)
        }
    }
    val title = stringResource(if (editingKey == null) R.string.custom_tag_add_key else R.string.custom_tag_edit_name)
    if (LocalUiEngine.current == UiEngine.SALT) {
        AddCustomTagDialogSalt(
            show, title, editingKey, inputState, nameState, availableKeys, error,
            onDismiss, onDismissFinished, onConfirm, onClearInputError,
        )
    } else {
        AddCustomTagDialogMiuix(
            show, title, editingKey, inputState, nameState, availableKeys, error,
            onDismiss, onDismissFinished, onConfirm, onClearInputError,
        )
    }
}

/** 候选标签只填入草稿，统一由对话框的确认操作添加。 */
@Composable
internal fun CustomTagSuggestionChips(keys: List<String>, onSelect: (String) -> Unit) {
    ChipGrid(
        modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp).verticalScroll(rememberScrollState()),
    ) {
        keys.forEach { key -> ManagedChip(text = key, onClick = { onSelect(key) }) }
    }
    Spacer(Modifier.height(16.dp))
}
