package com.lonx.lyrico.ui.components.editor

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme

@Composable
internal fun TagEditorFieldSalt(
    label: String,
    state: TextFieldState,
    inputTransformation: InputTransformation?,
    modifier: Modifier,
    textStyle: TextStyle?,
    collapsed: Boolean,
    grouped: Boolean,
    focused: Boolean,
    headerModifier: Modifier,
    inputModifier: Modifier,
    onLineCountChange: (Int) -> Unit,
    actions: @Composable RowScope.() -> Unit,
) {
    val contentTextStyle = textStyle ?: SaltTheme.textStyles.main
    val content: @Composable () -> Unit = {
        Column(
            Modifier.fillMaxWidth().border(
                width = 2.dp,
                color = if (focused) SaltTheme.colors.highlight else Color.Transparent,
                shape = SaltTheme.shapes.medium,
            ),
        ) {
            EditorFieldHeader(label = label, headerModifier = headerModifier, actions = actions)
            TagEditorTextInput(
                state = state,
                inputTransformation = inputTransformation,
                modifier = inputModifier,
                collapsed = collapsed,
                textStyle = contentTextStyle.copy(color = contentTextStyle.color.takeOrElse { SaltTheme.colors.text }),
                cursorColor = SaltTheme.colors.highlight,
                onLineCountChange = onLineCountChange,
            )
        }
    }
    if (grouped) RoundedColumn(modifier = modifier) { content() }
    else Box(modifier.fillMaxWidth()) { content() }
}
