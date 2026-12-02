package com.lonx.lyrico.ui.components.effect

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop

internal val LocalMiuixBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

/** Window-based dialogs and sheets need menus in a window above their owner. */
internal val LocalMiuixMenuWindowHost = staticCompositionLocalOf { false }

/** Records page content only; the Scaffold popup host must remain outside this container. */
@Composable
internal fun MiuixBackdropContent(content: @Composable () -> Unit) {
    val backdrop = LocalMiuixBackdrop.current
    Box(
        Modifier.fillMaxSize().then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
    ) {
        content()
    }
}
