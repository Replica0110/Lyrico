package com.lonx.lyrico.ui.components.effect

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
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
import top.yukonga.miuix.kmp.glass.GlassMotion
import top.yukonga.miuix.kmp.glass.GlassSearchOverlayDefaults
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.glass.glassShadow
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** A scoped surface for floating search controls, including the solid fallback. */
internal class FloatingSearchSurfaceMiuix(
    val backdrop: LayerBackdrop?,
    raised: State<Boolean>,
    shadowAlpha: State<Float>,
) {
    val raised by raised
    val shadowAlpha by shadowAlpha
}

@Composable
internal fun rememberFloatingSearchSurfaceMiuix(
    backdrop: LayerBackdrop?,
    scrollBehavior: PageScrollBehavior,
): FloatingSearchSurfaceMiuix {
    val raised = remember(backdrop, scrollBehavior) {
        derivedStateOf {
            backdrop != null && (scrollBehavior.isContentScrolled() || scrollBehavior.state.overscrollOffset < -1f)
        }
    }
    // 搜索框和所有自绘标签共用一次过渡，官方标签组件自行处理 raised 的变化。
    val shadowAlpha = animateFloatAsState(
        targetValue = if (raised.value) 1f else 0f,
        animationSpec = GlassMotion.topBarButtonFloat(),
        label = "SearchShadow",
    )
    return remember(backdrop, raised, shadowAlpha) { FloatingSearchSurfaceMiuix(backdrop, raised, shadowAlpha) }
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
    return glassShadow(shape, GlassSearchOverlayDefaults.shadow(), alpha = surface.shadowAlpha)
        .glassPanel(
            backdrop = surface.backdrop,
            shape = shape,
            style = GlassDefaults.style(isDark),
            material = GlassSearchOverlayDefaults.material(),
            stroke = GlassSearchOverlayDefaults.stroke(),
            shadow = null,
            shading = false,
            fallback = fallback,
        )
}
