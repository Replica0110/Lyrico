package com.lonx.lyrico.ui.components.bar

import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.IconButtonDefaults
import top.yukonga.miuix.kmp.glass.GlassIconButton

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
        GlassIconButton(
            onClick = { if (enabled) onClick() },
            modifier = modifier
                .graphicsLayer { alpha = if (enabled) 1f else 0.38f }
                .semantics { if (!enabled) disabled() },
            content = content,
        )
    } else {
        val buttonSize = LocalTopBarButtonSize.current
        val buttonModifier = if (buttonSize == Dp.Unspecified) modifier else modifier
            .sizeIn(minWidth = buttonSize, minHeight = buttonSize)
        IconButton(onClick, buttonModifier, enabled, holdDownState, backgroundColor, cornerRadius, minHeight, minWidth, content)
    }
}
