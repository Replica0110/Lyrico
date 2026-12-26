package com.lonx.lyrico.ui.components.message

import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.SaltTheme
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun messageAccent(): Color =
    if (LocalUiEngine.current == UiEngine.SALT) SaltTheme.colors.highlight else MiuixTheme.colorScheme.primary

@Composable
internal fun messageSurfaceModifier(): Modifier {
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
    return Modifier.dropShadow(shape, shadow).clip(shape).background(fill.copy(alpha = 1f))
}
