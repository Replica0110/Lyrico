// Adapted from compose-miuix-ui v0.9.5-rc06 GlassSearchOverlay.kt.
// Copyright 2026, compose-miuix-ui contributors
// SPDX-License-Identifier: Apache-2.0

package com.lonx.lyrico.ui.components.effect

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassSearchOverlayDefaults
import top.yukonga.miuix.kmp.glass.glass
import top.yukonga.miuix.kmp.glass.glassShadow
import top.yukonga.miuix.kmp.material.GlassMaterial
import top.yukonga.miuix.kmp.material.GlassMaterials
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.withUnderlayBlur
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal class FloatingSearchSurfaceMiuix(val backdrop: LayerBackdrop?, val raised: Boolean) {
    val inputPadding = if (backdrop != null) {
        PaddingValues(
            horizontal = GlassSearchOverlayDefaults.HorizontalPadding,
            vertical = GlassSearchOverlayDefaults.VerticalPadding,
        )
    } else {
        PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    }
}

@Composable
internal fun floatingSearchSurface(backdrop: LayerBackdrop?, behavior: PageScrollBehavior) =
    FloatingSearchSurfaceMiuix(backdrop, backdrop != null &&
        (behavior.isContentScrolled() || behavior.state.overscrollOffset < -1f))

internal val LocalFloatingSearchSurfaceMiuix = compositionLocalOf<FloatingSearchSurfaceMiuix?> { null }

// Match RC06 GlassTabRow's raw header backdrop and action-bar mask. The progressive
// backdrop belongs to GlassIconButton and is supplied by the top bar itself.
@Composable
internal fun searchHeaderMaterial(material: GlassMaterial): GlassMaterial {
    val dark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    return remember(material, dark) { material.withUnderlayBlur(GlassMaterials.actionBarMask(dark)) }
}

@Composable
internal fun SearchPillBackground(surface: FloatingSearchSurfaceMiuix, modifier: Modifier) {
    val backdrop = checkNotNull(surface.backdrop)
    val material = searchHeaderMaterial(GlassSearchOverlayDefaults.material())
    val progress = animateFloatAsState(if (surface.raised) 1f else 0f, tween(450, easing = LinearEasing), label = "SearchPill")
    val shape = GlassShape(GlassSearchOverlayDefaults.BarHeight / 2)
    Box(
        modifier.glassShadow(shape, GlassSearchOverlayDefaults.shadow(), progress.value)
            .background(MiuixTheme.colorScheme.surfaceContainerHigh, shape),
    ) {
        if (progress.value > 0.001f) {
            Box(
                Modifier.matchParentSize().graphicsLayer { alpha = progress.value }
                    .glass(
                        backdrop = backdrop,
                        shape = shape,
                        material = material,
                        stroke = GlassSearchOverlayDefaults.stroke(),
                        shading = false,
                    ),
            )
        }
    }
}

@Composable
internal fun Modifier.originalSearchSurface(selected: Boolean = false): Modifier {
    val colors = MiuixTheme.colorScheme
    val fill = if (selected) colors.primary else lerp(colors.surface, colors.background, 0.5f)
    val shape = RoundedCornerShape(50)
    return background(fill, shape).clip(shape).border(1.dp, colors.onSurface.copy(alpha = 0.08f), shape)
}
