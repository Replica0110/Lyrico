package com.lonx.lyrico.ui.components.button

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import com.lonx.lyrico.data.settings.UiEngine

import com.lonx.lyrico.ui.theme.LocalUiEngine

enum class PillButtonSize {
    Small,
    Medium,
    Large
}

@Immutable
data class PillButtonStyle(
    val height: Dp,
    val contentPadding: PaddingValues,
    val iconOnlyPadding: PaddingValues,
    val spacing: Dp,
    val shape: Shape,
    val textStyle: TextStyle,
    val selectedTextStyle: TextStyle = textStyle
)

@Immutable
data class PillButtonColors(
    val selectedContainerColor: Color,
    val selectedContentColor: Color,
    val containerColor: Color,
    val contentColor: Color,
    val disabledContainerColor: Color,
    val disabledContentColor: Color
) {
    fun containerColor(
        selected: Boolean,
        enabled: Boolean
    ): Color {
        return when {
            !enabled -> disabledContainerColor
            selected -> selectedContainerColor
            else -> containerColor
        }
    }

    fun contentColor(
        selected: Boolean,
        enabled: Boolean
    ): Color {
        return when {
            !enabled -> disabledContentColor
            selected -> selectedContentColor
            else -> contentColor
        }
    }
}

object PillButtonDefaults {
    @Composable
    fun style(size: PillButtonSize): PillButtonStyle = when (LocalUiEngine.current) {
        UiEngine.SALT -> pillButtonStyleSalt(size)
        UiEngine.MIUIX -> pillButtonStyleMiuix(size)
    }

    @Composable
    private fun themeColors(): PillButtonColors = when (LocalUiEngine.current) {
        UiEngine.SALT -> pillButtonColorsSalt()
        UiEngine.MIUIX -> pillButtonColorsMiuix()
    }

    @Composable
    fun defaultContainerColor(): Color = themeColors().containerColor

    @Composable
    fun colors(
        selectedContainerColor: Color = themeColors().selectedContainerColor,
        selectedContentColor: Color = themeColors().selectedContentColor,
        containerColor: Color = defaultContainerColor(),
        contentColor: Color = themeColors().contentColor,
        disabledContainerColor: Color = defaultContainerColor(),
        disabledContentColor: Color = themeColors().disabledContentColor
    ): PillButtonColors = PillButtonColors(
        selectedContainerColor = selectedContainerColor,
        selectedContentColor = selectedContentColor,
        containerColor = containerColor,
        contentColor = contentColor,
        disabledContainerColor = disabledContainerColor,
        disabledContentColor = disabledContentColor
    )

    /** 无底色、强调色文字的胶囊，用于面包屑、加载更多这类行内操作。 */
    @Composable
    fun plainColors(): PillButtonColors {
        val defaults = themeColors()
        return colors(
            selectedContainerColor = Color.Transparent,
            selectedContentColor = defaults.selectedContainerColor,
            containerColor = Color.Transparent,
            contentColor = defaults.selectedContainerColor,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = defaults.disabledContentColor,
        )
    }
}

@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    showText: Boolean = true,
    style: PillButtonStyle = PillButtonDefaults.style(PillButtonSize.Medium),
    colors: PillButtonColors = PillButtonDefaults.colors(),
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> PillButtonSalt(text, onClick, modifier, enabled, selected, showText, style, colors, leading, trailing)
        UiEngine.MIUIX -> PillButtonMiuix(text, onClick, modifier, enabled, selected, showText, style, colors, leading, trailing)
    }
}
