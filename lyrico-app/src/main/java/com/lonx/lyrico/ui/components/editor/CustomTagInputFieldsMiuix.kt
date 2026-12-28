package com.lonx.lyrico.ui.components.editor

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.dialog.MiuixDialogTextField

@Composable
internal fun CustomTagInputFieldsMiuix(
    nameState: TextFieldState,
    keyState: TextFieldState,
    valueState: TextFieldState,
    nameModifier: Modifier,
) {
    MiuixDialogTextField(
        state = nameState,
        label = stringResource(R.string.custom_tag_display_name),
        useLabelAsPlaceholder = true,
        modifier = nameModifier.fillMaxWidth(),
        lineLimits = TextFieldLineLimits.SingleLine,
    )
    Spacer(modifier = Modifier.height(12.dp))
    MiuixDialogTextField(
        state = keyState,
        label = stringResource(R.string.custom_tag_key),
        useLabelAsPlaceholder = true,
        modifier = Modifier.fillMaxWidth(),
        lineLimits = TextFieldLineLimits.SingleLine,
    )
    Spacer(modifier = Modifier.height(12.dp))
    MiuixDialogTextField(
        state = valueState,
        label = stringResource(R.string.label_custom_tag_value),
        useLabelAsPlaceholder = true,
        modifier = Modifier.fillMaxWidth(),
        lineLimits = TextFieldLineLimits.SingleLine,
    )
}
