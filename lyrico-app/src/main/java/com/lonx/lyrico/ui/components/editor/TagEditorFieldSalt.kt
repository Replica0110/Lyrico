package com.lonx.lyrico.ui.components.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.button.PillButtonSize
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text

@Composable
internal fun TagEditorFieldSalt(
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
    val contentTextStyle = textStyle ?: SaltTheme.textStyles.main
    val content: @Composable () -> Unit = {
        Column(
            Modifier.fillMaxWidth().border(
                width = 2.dp,
                color = if (focused) SaltTheme.colors.highlight else Color.Transparent,
                shape = SaltTheme.shapes.medium,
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
                            .background(SaltTheme.colors.text.copy(alpha = 0.06f))
                            .then(headerModifier)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        style = SaltTheme.textStyles.sub.copy(fontSize = 14.sp, lineHeight = 20.sp),
                        color = SaltTheme.colors.subText,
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
                textStyle = contentTextStyle.copy(color = contentTextStyle.color.takeOrElse { SaltTheme.colors.text }),
                cursorColor = SaltTheme.colors.highlight,
                onLineCountChange = onLineCountChange,
            )
        }
    }
    if (grouped) RoundedColumn(modifier = modifier) { content() }
    else Box(modifier.fillMaxWidth()) { content() }
}
