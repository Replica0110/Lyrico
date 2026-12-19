package com.lonx.lyrico.ui.screens.settings.editing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.dialog.MiuixDialog
import com.lonx.lyrico.ui.components.dialog.dialogInputFocusModifier
import com.lonx.lyrico.ui.screens.settings.CustomTagKeyError
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun AddCustomTagDialogMiuix(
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
    MiuixDialog(show = show, title = title, onDismissRequest = onDismiss, onDismissFinished = onDismissFinished) {
        Column(modifier = Modifier.fillMaxWidth()) {
            editingKey?.let { key ->
                Text(key, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = MiuixTheme.textStyles.footnote1.fontSize)
                Spacer(Modifier.height(12.dp))
            }
            TextField(
                state = nameState,
                label = stringResource(R.string.custom_tag_display_name),
                useLabelAsPlaceholder = true,
                modifier = Modifier.fillMaxWidth().then(dialogInputFocusModifier(nameState, show)),
                lineLimits = TextFieldLineLimits.SingleLine,
            )
            if (editingKey == null) {
                Spacer(Modifier.height(12.dp))
                CustomTagSuggestionsMiuix(availableKeys) { key ->
                    inputState.setTextAndPlaceCursorAtEnd(key)
                    onClearInputError()
                }
                TextField(
                    state = inputState,
                    label = stringResource(R.string.custom_tag_key_hint),
                    useLabelAsPlaceholder = true,
                    modifier = Modifier.fillMaxWidth(),
                    lineLimits = TextFieldLineLimits.MultiLine(),
                )
            }
            if (error != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = when (error) {
                        CustomTagKeyError.EMPTY -> stringResource(R.string.invalid_empty_input)
                        CustomTagKeyError.INVALID -> stringResource(R.string.custom_tag_key_invalid)
                        CustomTagKeyError.DUPLICATE -> stringResource(R.string.duplicate_item)
                    },
                    color = MiuixTheme.colorScheme.error,
                    fontSize = MiuixTheme.textStyles.footnote1.fontSize,
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(stringResource(R.string.cancel), onDismiss, Modifier.weight(1f))
                Spacer(Modifier.width(20.dp))
                TextButton(
                    text = stringResource(R.string.confirm),
                    onClick = { onConfirm(editingKey ?: inputState.text.toString(), nameState.text.toString()) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

@Composable
private fun CustomTagSuggestionsMiuix(keys: List<String>, onSelect: (String) -> Unit) {
    if (keys.isEmpty()) return
    Text(
        text = stringResource(R.string.custom_tag_library_section),
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        style = MiuixTheme.textStyles.footnote1,
    )
    Spacer(Modifier.height(8.dp))
    CustomTagSuggestionChips(keys, onSelect)
}
