package com.lonx.lyrico.ui.components.fab

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun GlassFabBackdropMiuix(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    background: @Composable () -> Unit,
    overlay: @Composable BoxScope.() -> Unit,
) {
    val backdrop = if (enabled && LocalMiuixBackdrop.current != null) {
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
