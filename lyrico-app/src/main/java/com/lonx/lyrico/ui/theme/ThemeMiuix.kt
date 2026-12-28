package com.lonx.lyrico.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.lonx.lyrico.data.settings.ThemeMode
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import com.lonx.lyrico.ui.components.effect.LocalMiuixPageBackdrop
import com.lonx.lyrico.ui.components.effect.LocalUiAppearance
import com.lonx.lyrico.ui.components.effect.MiuixPageBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

@Composable
internal fun LyricoMiuixTheme(
    colorMode: ThemeMode,
    keyColor: Color?,
    monetEnabled: Boolean,
    content: @Composable () -> Unit,
) {
    val controller =
        remember(colorMode, keyColor, monetEnabled) {
            if (monetEnabled) {
                when (colorMode) {
                    ThemeMode.LIGHT ->
                        ThemeController(ColorSchemeMode.MonetLight, keyColor = keyColor)
                    ThemeMode.DARK ->
                        ThemeController(ColorSchemeMode.MonetDark, keyColor = keyColor)
                    ThemeMode.AUTO ->
                        ThemeController(ColorSchemeMode.MonetSystem, keyColor = keyColor)
                }
            } else {
                when (colorMode) {
                    ThemeMode.LIGHT -> ThemeController(ColorSchemeMode.Light)
                    ThemeMode.DARK -> ThemeController(ColorSchemeMode.Dark)
                    ThemeMode.AUTO -> ThemeController(ColorSchemeMode.System)
                }
            }
        }
    MiuixTheme(controller = controller) {
        val glass = LocalUiEngine.current == UiEngine.MIUIX && LocalUiAppearance.current.miuixGlass
        val background = MiuixTheme.colorScheme.background
        val backdrop = if (glass) rememberLayerBackdrop(backgroundColor = background) else null
        val page = if (glass) remember(background) { MiuixPageBackdrop(background) } else null
        CompositionLocalProvider(
            LocalMiuixBackdrop provides backdrop,
            LocalMiuixPageBackdrop provides page,
            content = content,
        )
    }
}
