package com.lonx.lyrico.ui.components.effect

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassSearchOverlayDefaults
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** A scoped surface for floating search controls, including the solid fallback. */
internal class FloatingSearchSurfaceMiuix(
    val backdrop: LayerBackdrop?,
    scrollBehavior: PageScrollBehavior,
) {
    val raised by derivedStateOf {
        backdrop != null && (scrollBehavior.isContentScrolled() || scrollBehavior.state.overscrollOffset < -1f)
    }
}

internal val LocalFloatingSearchSurfaceMiuix = staticCompositionLocalOf<FloatingSearchSurfaceMiuix?> { null }

@Composable
internal fun Modifier.floatingSearchSurfaceMiuix(
    surface: FloatingSearchSurfaceMiuix,
    selected: Boolean = false,
): Modifier {
    val shape = remember { GlassShape(CornerSize(50), CornerSize(50), CornerSize(50), CornerSize(50)) }
    val colors = MiuixTheme.colorScheme
    val fill = if (selected) colors.primary else lerp(colors.surface, colors.background, 0.5f)
    val fallback = Modifier.background(fill, shape).clip(shape)
        .border(width = 1.dp, color = colors.onSurface.copy(alpha = 0.08f), shape = shape)
    if (selected || surface.backdrop == null) return then(fallback)
    val isDark = colors.background.luminance() < 0.5f
    return glassPanel(
        backdrop = surface.backdrop,
        shape = shape,
        style = GlassDefaults.style(isDark),
        material = GlassSearchOverlayDefaults.material(),
        stroke = GlassSearchOverlayDefaults.stroke(),
        shadow = if (surface.raised) GlassSearchOverlayDefaults.shadow() else null,
        shading = false,
        fallback = fallback,
    )
}
