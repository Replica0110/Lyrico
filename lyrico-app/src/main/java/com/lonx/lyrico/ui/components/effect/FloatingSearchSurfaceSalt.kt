@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.effect

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.dp
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.material.GlassEffect
import com.moriafly.salt.ui.material.GlassSource
import com.moriafly.salt.ui.material.glass

internal class FloatingSearchSurfaceSalt(val source: GlassSource, val effect: GlassEffect?)

internal val LocalFloatingSearchSurfaceSalt = staticCompositionLocalOf<FloatingSearchSurfaceSalt?> { null }

@Composable
internal fun Modifier.floatingSearchSurfaceSalt(
    surface: FloatingSearchSurfaceSalt,
    selected: Boolean = false,
): Modifier {
    val shape = remember { RoundedCornerShape(50) }
    val colors = SaltTheme.colors
    val fill = if (selected) colors.highlight else colors.subBackground.compositeOver(colors.background)
    val lifted = dropShadow(
        shape = shape,
        shadow = Shadow(radius = 4.dp, color = Color.Black.copy(alpha = 0.10f)),
    )
    val surfaceModifier = if (surface.effect == null) {
        lifted.background(fill, shape).clip(shape)
    } else {
        // Keep the same native blur surface when selection changes. Only the foreground
        // fill changes; its source registration and interaction state remain attached.
        lifted.glass(source = surface.source, shape = shape, effect = surface.effect)
            .background(if (selected) colors.highlight else Color.Transparent, shape)
    }
    return surfaceModifier.border(width = 1.dp, color = colors.stroke, shape = shape)
}
