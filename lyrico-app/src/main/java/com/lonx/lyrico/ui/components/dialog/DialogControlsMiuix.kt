package com.lonx.lyrico.ui.components.dialog

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.glass.GlassTextFieldDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val LocalGlassDialog = staticCompositionLocalOf { false }

@Composable
internal fun MiuixDialogButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = false,
) {
    if (LocalGlassDialog.current) {
        GlassDialogButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            role = if (primary) GlassDialogButtonRole.Primary else GlassDialogButtonRole.Normal,
        ) { Text(text) }
    } else {
        TextButton(
            text = text,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            colors = if (primary) ButtonDefaults.textButtonColorsPrimary() else ButtonDefaults.textButtonColors(),
        )
    }
}

@Composable
internal fun MiuixDialogTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: String = "",
    useLabelAsPlaceholder: Boolean = false,
    readOnly: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.Default,
    borderColor: Color = MiuixTheme.colorScheme.primary,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    if (LocalGlassDialog.current) {
        GlassTextField(
            state = state,
            modifier = modifier,
            label = label,
            useLabelAsPlaceholder = useLabelAsPlaceholder,
            readOnly = readOnly,
            keyboardOptions = keyboardOptions,
            lineLimits = lineLimits,
            colors = GlassTextFieldDefaults.textFieldColors(borderColor = borderColor),
            trailingIcon = trailingIcon,
        )
    } else {
        TextField(
            state = state,
            modifier = modifier,
            label = label,
            useLabelAsPlaceholder = useLabelAsPlaceholder,
            readOnly = readOnly,
            keyboardOptions = keyboardOptions,
            lineLimits = lineLimits,
            colors = TextFieldDefaults.textFieldColors(borderColor = borderColor),
            trailingIcon = trailingIcon,
        )
    }
}
