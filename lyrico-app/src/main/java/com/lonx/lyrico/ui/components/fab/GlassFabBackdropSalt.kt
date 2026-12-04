@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.fab

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.lonx.lyrico.data.settings.SaltFloatingBarEffect
import com.lonx.lyrico.ui.components.effect.LocalUiAppearance
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.material.GlassEffect
import com.moriafly.salt.ui.material.GlassSource
import com.moriafly.salt.ui.material.glassSource
import com.moriafly.salt.ui.material.rememberGlassSource

internal class GlassFabSurfaceSalt(
    val source: GlassSource,
    val effect: GlassEffect,
)

internal val LocalGlassFabSurfaceSalt = staticCompositionLocalOf<GlassFabSurfaceSalt?> { null }

@Composable
internal fun GlassFabBackdropSalt(
    modifier: Modifier = Modifier,
    background: @Composable () -> Unit,
    overlay: @Composable BoxScope.() -> Unit,
) {
    val source = rememberGlassSource()
    val popupColor = SaltTheme.colors.popup
    val appearance = LocalUiAppearance.current.saltFloatingBar
    val effect = remember(appearance, popupColor) {
        when {
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S || appearance == SaltFloatingBarEffect.SOLID ->
                GlassEffect.Solid(lightColor = popupColor, darkColor = popupColor)
            else -> GlassEffect.Blur
        }
    }
    val needsSource = effect !is GlassEffect.Solid
    val surface = remember(source, effect) { GlassFabSurfaceSalt(source = source, effect = effect) }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (needsSource) Modifier.glassSource(source) else Modifier),
        ) {
            background()
        }
        CompositionLocalProvider(LocalGlassFabSurfaceSalt provides surface) {
            overlay()
        }
    }
}
