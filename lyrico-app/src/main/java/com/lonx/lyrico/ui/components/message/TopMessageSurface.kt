@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.message

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.material.GlassEffect
import com.moriafly.salt.ui.material.GlassSource
import com.moriafly.salt.ui.material.glass
import com.moriafly.salt.ui.material.rememberGlassSource
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** The menu source includes the messages themselves. Capture only the page underneath them. */
@Composable
internal fun rememberMessageGlassSource(active: Boolean): GlassSource? =
    if (active && LocalUiEngine.current == UiEngine.SALT &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && LocalView.current.isHardwareAccelerated
    ) rememberGlassSource() else null

@Composable
internal fun messageAccent(): Color =
    if (LocalUiEngine.current == UiEngine.SALT) SaltTheme.colors.highlight else MiuixTheme.colorScheme.primary

@Composable
internal fun messageSurfaceModifier(saltSource: GlassSource?): Modifier {
    val salt = LocalUiEngine.current == UiEngine.SALT
    val canvas = if (salt) SaltTheme.colors.background else MiuixTheme.colorScheme.background
    val dark = canvas.luminance() < 0.5f
    val ink = if (salt) SaltTheme.colors.text else MiuixTheme.colorScheme.onSurfaceContainer
    val fill = when {
        salt -> SaltTheme.colors.popup.compositeOver(canvas)
        dark -> lerp(MiuixTheme.colorScheme.surfaceContainer, ink, 0.075f)
        else -> MiuixTheme.colorScheme.surfaceContainer
    }
    val shape = if (salt) SaltTheme.shapes.medium else RoundedCornerShape(CardDefaults.CornerRadius)
    val shadow = Shadow(
        radius = if (salt) 7.dp else 9.dp,
        color = if (dark) Color.Black.copy(alpha = 0.14f) else ink.copy(alpha = 0.07f),
        offset = DpOffset(0.dp, 2.dp),
    )
    // Keep the page covered even on frames where the blur source cannot draw.
    val base = Modifier.widthIn(max = 440.dp).dropShadow(shape, shadow)
        .background(fill.copy(alpha = 1f), shape).clip(shape)
    if (salt) {
        if (saltSource == null || shape !is RoundedCornerShape) return base
        return base.glass(source = saltSource, shape = shape, effect = GlassEffect.Blur)
            .background(fill.copy(alpha = if (dark) 0.70f else 0.40f))
    }
    // Never sample the activity through a dialog window's scrim.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        !LocalView.current.isHardwareAccelerated || LocalMessageWindows.current?.isEmpty() != true
    ) return base
    val backdrop = LocalMiuixBackdrop.current ?: return base
    return base.textureBlur(
        backdrop = backdrop,
        shape = shape,
        blurRadius = 16f, // Miuix applies the display density internally.
    ).background(fill.copy(alpha = if (dark) 0.78f else 0.66f))
}
