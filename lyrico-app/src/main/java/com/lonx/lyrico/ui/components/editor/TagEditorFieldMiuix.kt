package com.lonx.lyrico.ui.components.editor

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.button.PillButtonSize
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.squircle.squircleBorder

@Composable
internal fun TagEditorFieldMiuix(
    label: String,
    state: TextFieldState,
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
    // Match Miuix 0.9.5-rc04 TextFieldChrome's animated 2 dp focus border.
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
            Row(
                Modifier.fillMaxWidth().padding(start = 8.dp, end = 12.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.weight(1f)) {
                    Text(
                        text = label,
                        modifier = Modifier
                            .clip(PillButtonDefaults.style(PillButtonSize.Small).shape)
                            .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                            .then(headerModifier)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 14.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions,
                )
            }
            TagEditorTextInput(
                state = state,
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
