package com.lonx.lyrico.ui.components.editor

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.theme.LocalUiEngine

/**
 * 「添加自定义标签」输入弹窗，单曲编辑与批量编辑共用同一套输入契约：
 * 键名为空时不能确认；每次打开都会清空上一次的输入。
 */
@Composable
internal fun CustomTagInputDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: (key: String, value: String, name: String) -> Unit,
) {
    val keyState = remember { TextFieldState("") }
    val valueState = remember { TextFieldState("") }
    val nameState = remember { TextFieldState("") }
    val nameFocus = remember { FocusRequester() }

    LaunchedEffect(show) {
        if (show) {
            keyState.setTextAndPlaceCursorAtEnd("")
            valueState.setTextAndPlaceCursorAtEnd("")
            nameState.setTextAndPlaceCursorAtEnd("")
        }
    }

    YesNoDialog(
        show = show,
        title = stringResource(R.string.action_add_custom_tag),
        onDismissRequest = onDismissRequest,
        confirmEnabled = keyState.text.isNotBlank(),
        onConfirm = {
            val key = keyState.text.toString()
            if (key.isNotBlank()) onConfirm(key, valueState.text.toString(), nameState.text.toString())
        },
        content = {
            LaunchedEffect(show) { if (show) nameFocus.requestFocus() }
            when (LocalUiEngine.current) {
                UiEngine.SALT -> CustomTagInputFieldsSalt(nameState, keyState, valueState, nameFocus)
                UiEngine.MIUIX -> CustomTagInputFieldsMiuix(nameState, keyState, valueState, nameFocus)
            }
        },
    )
}
