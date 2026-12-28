package com.lonx.lyrico.ui.components.bar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.IconButtonDefaults
import top.yukonga.miuix.kmp.glass.GlassIconButton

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
    indicator: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    if (LocalGlassTopBar.current) {
        GlassIconButton(
            // Non-progressive GlassBottomSheet has no inherited header backdrop in RC06.
            backdrop = LocalMiuixBackdrop.current,
            onClick = { if (enabled) onClick() },
            modifier = modifier
                .graphicsLayer { alpha = if (enabled) 1f else 0.38f }
                .semantics { if (!enabled) disabled() },
        ) {
            if (indicator != null) indicator()
            else Box(Modifier.size(28.dp), propagateMinConstraints = true) { content() }
        }
    } else {
        IconButton(onClick, modifier, enabled, holdDownState, backgroundColor, cornerRadius, minHeight, minWidth, indicator ?: content)
    }
}
