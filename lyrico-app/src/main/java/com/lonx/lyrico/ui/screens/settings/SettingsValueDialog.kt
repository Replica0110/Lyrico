@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.DialogWithValue
import com.lonx.lyrico.ui.components.dialog.MiuixDialog
import com.lonx.lyrico.ui.components.dialog.MiuixDialogButton
import com.lonx.lyrico.ui.components.dialog.MiuixDialogTextField
import com.lonx.lyrico.ui.components.dialog.SaltInputDialog
import com.lonx.lyrico.ui.components.dialog.dialogInputFocusModifier
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text as SaltText
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun <T : Any> SettingsValueDialog(
    show: Boolean,
    title: String,
    initialValue: String,
    hint: String,
    invalidMessage: String,
    keyboardType: KeyboardType,
    parseValue: (String) -> T?,
    onDismiss: () -> Unit,
    trimInput: Boolean = true,
    onSave: (T) -> Unit,
) {
    // 退场时沿用原条目的标题和校验条件，避免已保存的内容被判为重复。
    val content = if (show) title to parseValue else null
    DialogWithValue(content, contentKey = { Unit }) { (displayedTitle, parse), visible, finish ->
        val state = rememberTextFieldState(initialText = initialValue)
        val raw = state.text.toString()
        val input = raw.trim()
        val value = parse(if (trimInput) input else raw)
        val partialDecimal = keyboardType == KeyboardType.DecimalSigned &&
            (input == "-" || input == "-." || input == "-,")
        val showError = input.isNotEmpty() && !partialDecimal && value == null
        val keyboard = KeyboardOptions(keyboardType = keyboardType)
        val onConfirm = {
            if (visible && value != null) {
                onDismiss()
                onSave(value)
            }
        }

        when (LocalUiEngine.current) {
            UiEngine.SALT -> SaltInputDialog(
                show = visible,
                title = displayedTitle,
                state = state,
                hint = hint,
                keyboardOptions = keyboard,
                confirmEnabled = value != null,
                cancelText = stringResource(R.string.cancel),
                confirmText = stringResource(R.string.confirm),
                onDismissRequest = onDismiss,
                onDismissFinished = finish,
                onConfirm = onConfirm,
                status = { InputWarning(showError, invalidMessage) },
            )
            UiEngine.MIUIX -> MiuixDialog(
                show = visible,
                title = displayedTitle,
                onDismissRequest = onDismiss,
                onDismissFinished = finish,
            ) {
                Column {
                    MiuixDialogTextField(
                        state = state,
                        label = hint,
                        useLabelAsPlaceholder = true,
                        borderColor = if (showError) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.primary,
                        keyboardOptions = keyboard,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        modifier = Modifier.fillMaxWidth().then(dialogInputFocusModifier(state, visible)),
                    )
                    InputWarning(showError, invalidMessage)
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.SpaceBetween) {
                        MiuixDialogButton(stringResource(R.string.cancel), onDismiss, Modifier.weight(1f))
                        Spacer(Modifier.width(12.dp))
                        MiuixDialogButton(
                            stringResource(R.string.confirm),
                            onConfirm,
                            Modifier.weight(1f),
                            enabled = value != null,
                            primary = true,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InputWarning(visible: Boolean, message: String) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        val salt = LocalUiEngine.current == UiEngine.SALT
        val color = if (salt) SaltTheme.colors.error else MiuixTheme.colorScheme.error
        Row(
            modifier = Modifier.fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 8.dp)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(LucideIcons.Info, contentDescription = null, modifier = Modifier.size(16.dp), tint = color)
            if (salt) {
                SaltText(message, color = color, style = SaltTheme.textStyles.sub)
            } else {
                Text(message, color = color, style = MiuixTheme.textStyles.footnote1)
            }
        }
    }
}
