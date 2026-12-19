@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.settings.editing

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.dialog.SaltConfirmDialog
import com.lonx.lyrico.ui.components.dialog.dialogInputFocusModifier
import com.lonx.lyrico.ui.components.input.SaltTextInput
import com.lonx.lyrico.ui.screens.settings.CustomTagKeyError
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text


@Composable
internal fun AddCustomTagDialogSalt(
    show: Boolean,
    title: String,
    editingKey: String?,
    inputState: TextFieldState,
    nameState: TextFieldState,
    availableKeys: List<String>,
    error: CustomTagKeyError?,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onConfirm: (String, String) -> Unit,
    onClearInputError: () -> Unit,
) {
    val errorText = when (error) {
        null -> stringResource(R.string.custom_tag_key_hint)
        CustomTagKeyError.EMPTY -> stringResource(R.string.invalid_empty_input)
        CustomTagKeyError.INVALID -> stringResource(R.string.custom_tag_key_invalid)
        CustomTagKeyError.DUPLICATE -> stringResource(R.string.duplicate_item)
    }
    SaltConfirmDialog(
        show = show, title = title,
        onDismissRequest = onDismiss,
        onConfirm = { onConfirm(editingKey ?: inputState.text.toString(), nameState.text.toString()) },
        cancelText = stringResource(R.string.cancel), confirmText = stringResource(R.string.confirm),
        dismissOnConfirm = false,
        onDismissFinished = onDismissFinished,
    ) {
        editingKey?.let { key ->
            Text(text = key, color = SaltTheme.colors.subText, style = SaltTheme.textStyles.sub)
            Spacer(Modifier.height(8.dp))
        }
        RoundedColumn(paddingValues = PaddingValues(0.dp)) {
            SaltTextInput(
                state = nameState,
                hint = stringResource(R.string.custom_tag_display_name),
                modifier = dialogInputFocusModifier(nameState, show),
            )
        }
        if (editingKey == null) {
            Spacer(Modifier.height(8.dp))
            CustomTagSuggestionsSalt(availableKeys) { key ->
                inputState.setTextAndPlaceCursorAtEnd(key)
                onClearInputError()
            }
            RoundedColumn(paddingValues = PaddingValues(0.dp)) {
                SaltTextInput(
                    state = inputState,
                    hint = stringResource(R.string.custom_tag_key_hint),
                    hintMaxLines = 3,
                    error = if (error == null) null else errorText,
                )
            }
        }
    }
}

@Composable
private fun CustomTagSuggestionsSalt(keys: List<String>, onSelect: (String) -> Unit) {
    if (keys.isEmpty()) return
    Text(
        text = stringResource(R.string.custom_tag_library_section),
        color = SaltTheme.colors.subText,
        style = SaltTheme.textStyles.sub,
    )
    Spacer(Modifier.height(8.dp))
    CustomTagSuggestionChips(keys, onSelect)
}
