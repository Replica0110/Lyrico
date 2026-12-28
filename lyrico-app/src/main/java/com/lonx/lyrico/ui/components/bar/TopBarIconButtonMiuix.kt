package com.lonx.lyrico.ui.components.bar

import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.lonx.lyrico.ui.components.button.MiuixGlassIconButton
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.IconButtonDefaults

internal val LocalTopBarButtonSize = staticCompositionLocalOf<Dp> { Dp.Unspecified }

/** Glass headers supply the native button material; other locations retain the basic button. */
@Composable
internal fun MiuixTopBarIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    holdDownState: Boolean = false,
    backgroundColor: Color = Color.Unspecified,
    cornerRadius: Dp = IconButtonDefaults.CornerRadius,
    minHeight: Dp = IconButtonDefaults.MinHeight,
    minWidth: Dp = IconButtonDefaults.MinWidth,
    content: @Composable () -> Unit,
) {
    if (LocalGlassTopBar.current) {
        MiuixGlassIconButton(onClick = onClick, enabled = enabled, modifier = modifier, content = content)
    } else {
        val buttonSize = LocalTopBarButtonSize.current
        val buttonModifier = if (buttonSize == Dp.Unspecified) modifier else modifier
            .sizeIn(minWidth = buttonSize, minHeight = buttonSize)
        IconButton(onClick, buttonModifier, enabled, holdDownState, backgroundColor, cornerRadius, minHeight, minWidth, content)
    }
}
