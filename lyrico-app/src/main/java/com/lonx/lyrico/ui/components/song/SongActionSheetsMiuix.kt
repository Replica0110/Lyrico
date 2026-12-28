package com.lonx.lyrico.ui.components.song

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.ui.components.dialog.MiuixDialogTextField
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun RenameSongInputMiuix(
    nameState: TextFieldState,
    oldName: String,
    extensionDot: String,
    modifier: Modifier = Modifier,
) {
    MiuixDialogTextField(
        state = nameState,
        modifier = modifier.fillMaxWidth(),
        trailingIcon = {
            if (extensionDot.isNotEmpty()) {
                Text(
                    text = extensionDot,
                    style = MiuixTheme.textStyles.footnote1,
                    modifier = Modifier.padding(end = 12.dp),
                )
            }
        },
        lineLimits = TextFieldLineLimits.SingleLine,
    )
}
