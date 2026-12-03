@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.song

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.ui.components.input.SaltTextInput
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text

@Composable
internal fun RenameSongInputSalt(
    nameState: TextFieldState,
    oldName: String,
    extensionDot: String,
    modifier: Modifier = Modifier,
) {
    RoundedColumn(paddingValues = PaddingValues(0.dp)) {
        SaltTextInput(state = nameState, hint = oldName, modifier = modifier)
    }
    if (extensionDot.isNotEmpty()) {
        Text(
            text = extensionDot,
            style = SaltTheme.textStyles.sub,
            color = SaltTheme.colors.subText,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}
