package com.lonx.lyrico.ui.components.effect

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.material.GlassMaterials
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** A scoped surface for floating search controls, including the solid fallback. */
internal class FloatingSearchSurfaceMiuix(val backdrop: LayerBackdrop?)

internal val LocalFloatingSearchSurfaceMiuix = staticCompositionLocalOf<FloatingSearchSurfaceMiuix?> { null }

@Composable
internal fun Modifier.floatingSearchSurfaceMiuix(
    surface: FloatingSearchSurfaceMiuix,
    selected: Boolean = false,
): Modifier {
    val shape = remember { GlassShape(CornerSize(50), CornerSize(50), CornerSize(50), CornerSize(50)) }
    val colors = MiuixTheme.colorScheme
    val fill = if (selected) colors.primary else lerp(colors.surface, colors.background, 0.5f)
    val fallback = Modifier.dropShadow(
        shape = shape,
        shadow = Shadow(radius = 4.dp, color = Color.Black.copy(alpha = 0.10f)),
    ).background(fill, shape).clip(shape)
    if (selected || surface.backdrop == null) return then(fallback)
    val isDark = colors.background.luminance() < 0.5f
    return glassPanel(
        backdrop = surface.backdrop,
        shape = shape,
        style = GlassDefaults.style(isDark),
        material = GlassMaterials.puredThinGlass(isDark),
        stroke = GlassEdgeStrokes.forTheme(isDark),
        shadow = GlassShadows.Float,
        shading = false,
        fallback = fallback,
    )
}
