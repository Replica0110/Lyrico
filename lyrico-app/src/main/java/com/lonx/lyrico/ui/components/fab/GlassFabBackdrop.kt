package com.lonx.lyrico.ui.components.fab

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine
import top.yukonga.miuix.kmp.blur.LayerBackdrop

internal val LocalGlassFabSurfaceMiuix = staticCompositionLocalOf<LayerBackdrop?> { null }

/**
 * 为悬浮玻璃菜单采集底层页面内容，确保 Miuix 与 SaltUI 都能获得真实的背景模糊与折射效果。
 */
@Composable
fun GlassFabBackdrop(
    modifier: Modifier = Modifier,
    background: @Composable () -> Unit,
    overlay: @Composable BoxScope.() -> Unit,
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> GlassFabBackdropSalt(modifier = modifier, background = background, overlay = overlay)
        UiEngine.MIUIX -> GlassFabBackdropMiuix(modifier = modifier, background = background, overlay = overlay)
    }
}
