@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.message

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalDensity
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
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Salt's menu source contains the host itself. Record just the page while a message needs it. */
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
    val shape = RoundedCornerShape(if (salt) 10.dp else 9.dp)
    val shadow = Shadow(
        radius = if (salt) 7.dp else 9.dp,
        color = if (dark) Color.Black.copy(alpha = 0.14f) else ink.copy(alpha = 0.07f),
        offset = DpOffset(0.dp, 2.dp),
    )
    val base = Modifier.dropShadow(shape, shadow).clip(shape)
    // A dialog popup is a separate window. Never sample the activity through its scrim.
    val backdrop = if (!salt && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        LocalView.current.isHardwareAccelerated && LocalMessageWindows.current?.isEmpty() == true
    ) LocalMiuixBackdrop.current else null
    val blurred = when {
        saltSource != null -> base.glass(source = saltSource, shape = shape, effect = GlassEffect.Blur)
        backdrop != null -> base.textureBlur(
            backdrop = backdrop,
            shape = shape,
            blurRadius = with(LocalDensity.current) { 16.dp.toPx() },
        )
        else -> return base.background(fill)
    }
    // Salt's blur already includes a tint. Keep roughly a third of the blurred backdrop
    // visible in light mode and a fifth in dark mode, where bright artwork can wash out text.
    val tintAlpha = when {
        salt -> if (dark) 0.70f else 0.40f
        else -> if (dark) 0.78f else 0.66f
    }
    val tint = fill.copy(alpha = tintAlpha)
    // A software canvas skips the blur pass entirely.
    return blurred.drawBehind {
        drawRect(if (drawContext.canvas.nativeCanvas.isHardwareAccelerated) tint else fill)
    }
}
