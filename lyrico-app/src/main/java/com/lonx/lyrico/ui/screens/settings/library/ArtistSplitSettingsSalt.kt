@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.settings.library

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.dialog.SaltConfirmDialog
import com.lonx.lyrico.ui.components.dialog.SaltDialogButton
import com.lonx.lyrico.ui.components.dialog.dialogInputFocusModifier
import com.lonx.lyrico.ui.components.input.SaltTextInput
import com.moriafly.salt.ui.ButtonAppearance
import com.moriafly.salt.ui.ButtonIntent
import com.moriafly.salt.ui.RoundedColumn


@Composable
internal fun ArtistSplitRuleDialogSalt(
    show: Boolean,
    title: String,
    inputState: TextFieldState,
    text: String,
    hint: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onDelete: (() -> Unit)?,
) {
    if (show) SaltConfirmDialog(
        title = title,
        onDismissRequest = onDismiss,
        onConfirm = { onSave(text) },
        cancelText = stringResource(R.string.cancel),
        confirmText = stringResource(R.string.confirm),
        dismissOnConfirm = false,
        leadingAction = if (onDelete != null) {
            {
                SaltDialogButton(
                    text = stringResource(R.string.common_delete),
                    onClick = onDelete,
                    modifier = Modifier.weight(1f),
                    appearance = ButtonAppearance.Plain,
                    intent = ButtonIntent.Destructive,
                )
            }
        } else null,
    ) {
        RoundedColumn(paddingValues = PaddingValues(0.dp)) {
            SaltTextInput(state = inputState, hint = hint, modifier = dialogInputFocusModifier(inputState, show))
        }
    }
}
