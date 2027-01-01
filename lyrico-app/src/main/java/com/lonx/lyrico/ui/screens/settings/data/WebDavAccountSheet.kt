@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.settings.data

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.settings.backup.webdav.WebDavAccount
import com.lonx.lyrico.data.settings.backup.webdav.WebDavIssue
import com.lonx.lyrico.ui.components.dialog.MiuixDialogTextField
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.components.message.TopMessage
import com.lonx.lyrico.ui.components.sheet.ItemMenuAction
import com.lonx.lyrico.ui.components.sheet.SheetItemGroup
import com.lonx.lyrico.ui.components.sheet.YesNoBottomSheet
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.ItemEdit
import com.moriafly.salt.ui.ItemEditPassword
import com.moriafly.salt.ui.RoundedColumn
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton

@Composable
internal fun WebDavAccountSheet(
    show: Boolean,
    status: WebDavStatus,
    onDismiss: () -> Unit,
    onTest: suspend (WebDavAccount) -> WebDavIssue?,
    onConnect: (WebDavAccount) -> Unit,
    onRemove: () -> Unit,
) {
    val serverUrl = remember(status.serverUrl) { TextFieldState(status.serverUrl) }
    val path = remember(status.path) { TextFieldState(status.path) }
    val user = remember(status.user) { TextFieldState(status.user) }
    // 凭据只保留在当前表单中，不写入可恢复的界面状态。
    val password = remember { TextFieldState() }
    var removing by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    val busy = status.busy || testing
    val connected = status.serverUrl.isNotBlank()
    val url = serverUrl.text.toString().trim()
    val username = user.text.toString().trim()
    val folder = path.text.toString().trim().trim('/')
    val savedAccount = status.matchesAccount(url, username)
    val canTest = url.isNotEmpty() && username.isNotEmpty() && ':' !in username &&
        (password.text.isNotEmpty() || savedAccount)
    val canSave = canTest && (password.text.isNotEmpty() || folder != status.path)

    fun account() = WebDavAccount(url, folder, username, password.text.toString())

    YesNoBottomSheet(
        show = show,
        title = stringResource(R.string.dav_account),
        allowDismiss = !status.busy,
        cancelEnabled = !status.busy,
        confirmEnabled = show && !busy && canSave,
        confirmText = stringResource(when {
            status.busy -> R.string.dav_busy
            connected -> R.string.source_config_save
            else -> R.string.dav_connect
        }),
        onDismissRequest = onDismiss,
        onDismissFinished = {
            serverUrl.setTextAndPlaceCursorAtEnd(status.serverUrl)
            path.setTextAndPlaceCursorAtEnd(status.path)
            user.setTextAndPlaceCursorAtEnd(status.user)
            password.setTextAndPlaceCursorAtEnd("")
            removing = false
            testing = false
        },
        onConfirm = { onConnect(account()) },
    ) {
        WebDavFields {
            AccountField(serverUrl, stringResource(R.string.dav_server_url), KeyboardType.Uri, busy)
            AccountField(path, stringResource(R.string.dav_path), KeyboardType.Text, busy)
            AccountField(user, stringResource(R.string.dav_user), KeyboardType.Text, busy)
            AccountField(password, stringResource(R.string.dav_password), KeyboardType.Password, busy, ImeAction.Done)
        }
        if (LocalUiEngine.current == UiEngine.MIUIX) Spacer(Modifier.height(8.dp))
        SheetItemGroup {
            val focus = LocalFocusManager.current
            val keyboard = LocalSoftwareKeyboardController.current
            ItemMenuAction(
                title = stringResource(R.string.dav_test),
                icon = LucideIcons.Activity,
                enabled = show && !busy && canTest,
                onClick = {
                    focus.clearFocus()
                    keyboard?.hide()
                    testing = true
                },
            )
            if (connected || status.storageError) {
                ItemMenuAction(
                    title = stringResource(R.string.dav_remove),
                    icon = LucideIcons.Trash,
                    tone = PreferenceIconTone.Danger,
                    enabled = !busy,
                    onClick = { removing = true },
                )
            }
        }
    }
    if (show && testing) {
        val context = LocalContext.current
        val messages = LocalTopMessages.current
        LaunchedEffect(Unit) {
            val progress = messages.show(context.getString(R.string.dav_testing), MessageKind.Progress)
            try {
                val issue = onTest(account())
                val result = if (issue == null) {
                    TopMessage(context.getString(R.string.dav_test_success), MessageKind.Success)
                } else {
                    TopMessage(context.getString(issue.message), MessageKind.Error)
                }
                progress.update(result)
            } finally {
                if (progress.message.kind == MessageKind.Progress) progress.dismiss()
                testing = false
            }
        }
    }
    YesNoDialog(
        show = show && removing,
        title = stringResource(R.string.dav_remove),
        summary = stringResource(R.string.dav_remove_hint),
        confirmText = stringResource(R.string.replacement_remove),
        confirmEnabled = !status.busy,
        onDismissRequest = { removing = false },
        onConfirm = {
            onDismiss()
            onRemove()
        },
    )
}

@Composable
private fun WebDavFields(content: @Composable ColumnScope.() -> Unit) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> RoundedColumn(content = content)
        UiEngine.MIUIX -> Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
private fun AccountField(
    state: TextFieldState,
    hint: String,
    type: KeyboardType,
    readOnly: Boolean = false,
    imeAction: ImeAction = ImeAction.Next,
) {
    val secure = type == KeyboardType.Password
    val options = KeyboardOptions(keyboardType = type, autoCorrectEnabled = false, imeAction = imeAction)
    val modifier = Modifier.fillMaxWidth().semantics { contentDescription = hint }
    if (LocalUiEngine.current == UiEngine.SALT) {
        val onChange: (String) -> Unit = { text ->
            state.setTextAndPlaceCursorAtEnd(text.filterNot { it == '\r' || it == '\n' })
        }
        if (secure) {
            ItemEditPassword(
                text = state.text.toString(), onChange = onChange, modifier = modifier, hint = hint,
                readOnly = readOnly, keyboardOptions = options,
            )
        } else {
            ItemEdit(
                text = state.text.toString(), onChange = onChange, modifier = modifier, hint = hint,
                readOnly = readOnly, keyboardOptions = options,
            )
        }
        return
    }

    var visible by remember { mutableStateOf(false) }
    MiuixDialogTextField(
        state = state,
        modifier = modifier,
        label = hint,
        readOnly = readOnly,
        keyboardOptions = options,
        lineLimits = TextFieldLineLimits.SingleLine,
        outputTransformation = if (secure && !visible) OutputTransformation {
            for (index in 0 until length) replace(index, index + 1, "•")
        } else null,
        trailingIcon = if (secure) {
            {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        imageVector = if (visible) LucideIcons.EyeOff else LucideIcons.Eye,
                        contentDescription = stringResource(if (visible) R.string.password_hide else R.string.password_show),
                    )
                }
            }
        } else null,
    )
}
