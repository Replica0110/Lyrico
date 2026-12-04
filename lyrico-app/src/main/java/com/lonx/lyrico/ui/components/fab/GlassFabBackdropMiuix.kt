package com.lonx.lyrico.ui.components.fab

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import com.lonx.lyrico.data.settings.MiuixFloatingBarEffect
import com.lonx.lyrico.ui.components.effect.LocalUiAppearance
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun GlassFabBackdropMiuix(
    modifier: Modifier = Modifier,
    background: @Composable () -> Unit,
    overlay: @Composable BoxScope.() -> Unit,
) {
    val enabled = LocalUiAppearance.current.miuixFloatingBar == MiuixFloatingBarEffect.GLASS &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val backdrop = if (enabled) {
        rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.background)
    } else {
        null
    }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
        ) {
            background()
        }
        CompositionLocalProvider(LocalGlassFabSurfaceMiuix provides backdrop) {
            overlay()
        }
    }
}
