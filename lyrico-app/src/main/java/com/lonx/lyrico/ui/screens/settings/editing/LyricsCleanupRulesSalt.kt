@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.settings.editing

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.dialog.SaltConfirmDialog
import com.lonx.lyrico.ui.components.dialog.dialogInputFocusModifier
import com.lonx.lyrico.ui.components.input.SaltTextInput
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text


@Composable
internal fun CleanupHintSalt() {
    Text(
        text = stringResource(R.string.non_lyrics_cleanup_rules_hint),
        color = SaltTheme.colors.subText,
        style = SaltTheme.textStyles.sub,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
    )
}

@Composable
internal fun CleanupRuleInputDialogSalt(
    show: Boolean,
    title: String,
    inputState: TextFieldState,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onSave: () -> Unit,
) {
    SaltConfirmDialog(
        show = show, title = title, onDismissRequest = onDismiss, onConfirm = onSave,
        onDismissFinished = onDismissFinished,
        cancelText = stringResource(R.string.cancel), confirmText = stringResource(R.string.confirm),
        dismissOnConfirm = false,
    ) {
        RoundedColumn(paddingValues = PaddingValues(0.dp)) {
            SaltTextInput(
                state = inputState,
                modifier = dialogInputFocusModifier(inputState, show),
                hint = stringResource(R.string.non_lyrics_cleanup_rule_input_hint),
                hintMaxLines = 3,
                error = errorMessage,
            )
        }
    }
}
