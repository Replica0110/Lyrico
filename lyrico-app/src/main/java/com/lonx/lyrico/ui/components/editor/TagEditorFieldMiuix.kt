package com.lonx.lyrico.ui.components.editor

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun TagEditorFieldMiuix(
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
    val contentTextStyle = textStyle ?: MiuixTheme.textStyles.main
    val colors = TextFieldDefaults.textFieldColors()
    // TextFieldDefaults.BorderWidth 在 Miuix 内部可见，编辑器与原生输入框保持相同的聚焦边框。
    val borderWidth = animateDpAsState(if (focused) 2.dp else 0.dp, label = "TagEditorFocusBorderWidth")
    val borderColor = animateColorAsState(
        if (focused) colors.borderColor else colors.backgroundColor,
        label = "TagEditorFocusBorderColor",
    )
    val content: @Composable () -> Unit = {
        Column(
            Modifier.fillMaxWidth().squircleBorder(
                width = { borderWidth.value },
                color = { borderColor.value },
                cornerRadius = TextFieldDefaults.CornerRadius,
            ),
        ) {
            EditorFieldHeader(label = label, headerModifier = headerModifier, actions = actions)
            TagEditorTextInput(
                state = state,
                inputTransformation = inputTransformation,
                modifier = inputModifier,
                collapsed = collapsed,
                textStyle = contentTextStyle.copy(color = contentTextStyle.color.takeOrElse { MiuixTheme.colorScheme.onSurface }),
                cursorColor = MiuixTheme.colorScheme.primary,
                onLineCountChange = onLineCountChange,
            )
        }
    }
    if (grouped) {
        Card(
            modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            cornerRadius = TextFieldDefaults.CornerRadius,
            colors = CardDefaults.defaultColors(color = colors.backgroundColor),
        ) { content() }
    } else Box(modifier.fillMaxWidth()) { content() }
}
