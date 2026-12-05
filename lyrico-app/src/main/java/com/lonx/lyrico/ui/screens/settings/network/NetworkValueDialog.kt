@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.settings.network

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.settings.parseNetworkProxyAddress
import com.lonx.lyrico.ui.components.dialog.MiuixDialog
import com.lonx.lyrico.ui.components.dialog.SaltInputDialog
import com.lonx.lyrico.ui.components.dialog.dialogInputFocusModifier
import com.lonx.lyrico.ui.theme.LocalUiEngine
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun NetworkValueDialog(
    title: String,
    initialValue: String,
    proxy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val state = rememberTextFieldState(initialText = initialValue)
    val value = state.text.toString().trim()
    val valid = if (proxy) parseNetworkProxyAddress(value) != null else value.toIntOrNull()?.let { it in 1..120 } == true
    val hint = stringResource(if (proxy) R.string.network_proxy_address_hint else R.string.network_timeout_hint)
    val error = if (value.isNotEmpty() && !valid) {
        stringResource(if (proxy) R.string.network_proxy_address_invalid else R.string.network_timeout_hint)
    } else null
    val keyboard = KeyboardOptions(keyboardType = if (proxy) KeyboardType.Uri else KeyboardType.Number)

    when (LocalUiEngine.current) {
        UiEngine.SALT -> SaltInputDialog(
            title = title,
            state = state,
            hint = hint,
            keyboardOptions = keyboard,
            confirmEnabled = valid,
            cancelText = stringResource(R.string.cancel),
            confirmText = stringResource(R.string.confirm),
            onDismissRequest = onDismiss,
            onConfirm = { if (valid) onSave(value) },
            status = {
                error?.let { com.moriafly.salt.ui.Text(it, color = com.moriafly.salt.ui.SaltTheme.colors.error) }
            },
        )
        UiEngine.MIUIX -> MiuixDialog(show = true, title = title, onDismissRequest = onDismiss) {
            Column {
                TextField(
                    state = state,
                    label = hint,
                    useLabelAsPlaceholder = true,
                    keyboardOptions = keyboard,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    modifier = Modifier.fillMaxWidth().then(dialogInputFocusModifier(state)),
                )
                error?.let { Text(it, color = MiuixTheme.colorScheme.error) }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(stringResource(R.string.cancel), onDismiss, Modifier.weight(1f))
                    Spacer(Modifier.width(12.dp))
                    TextButton(
                        stringResource(R.string.confirm),
                        { if (valid) onSave(value) },
                        Modifier.weight(1f),
                        enabled = valid,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        }
    }
}
