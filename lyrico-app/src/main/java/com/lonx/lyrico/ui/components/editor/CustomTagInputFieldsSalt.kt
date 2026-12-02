@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.input.SaltTextInput
import com.moriafly.salt.ui.RoundedColumn

@Composable
internal fun CustomTagInputFieldsSalt(
    nameState: TextFieldState,
    keyState: TextFieldState,
    valueState: TextFieldState,
    nameFocus: FocusRequester,
) {
    // 输入框各自独立成卡片，与页面里的分组输入保持一致。
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RoundedColumn(paddingValues = PaddingValues(0.dp)) {
            SaltTextInput(
                state = nameState,
                hint = stringResource(R.string.custom_tag_display_name),
                modifier = Modifier.focusRequester(nameFocus),
            )
        }
        RoundedColumn(paddingValues = PaddingValues(0.dp)) {
            SaltTextInput(
                state = keyState,
                hint = stringResource(R.string.custom_tag_key),
                hintMaxLines = 3,
            )
        }
        RoundedColumn(paddingValues = PaddingValues(0.dp)) {
            SaltTextInput(
                state = valueState,
                hint = stringResource(R.string.label_custom_tag_value),
                hintMaxLines = 3,
            )
        }
    }
}
