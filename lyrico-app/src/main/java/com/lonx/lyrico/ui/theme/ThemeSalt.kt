package com.lonx.lyrico.ui.theme

import androidx.compose.foundation.Indication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.lonx.lyrico.data.settings.SaltTopBarEffect
import com.lonx.lyrico.data.settings.ThemeMode
import com.lonx.lyrico.ui.components.effect.LocalUiAppearance
import com.lonx.lyrico.ui.components.effect.SaltPopupMenuBackdrop
import com.lonx.lyrico.ui.components.sheet.ProvideSaltSheetHost
import com.moriafly.salt.ui.SaltColors
import com.moriafly.salt.ui.SaltConfigs
import com.moriafly.salt.ui.SaltDynamicColors
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltUiApi
import com.moriafly.salt.ui.screen.BasicScreenStyle

@OptIn(UnstableSaltUiApi::class)
@Composable
internal fun LyricoSaltTheme(
    colorMode: ThemeMode,
    accent: Color,
    monetEnabled: Boolean,
    indication: Indication,
    content: @Composable () -> Unit,
) {
    val dark =
        when (colorMode) {
            ThemeMode.AUTO -> isSystemInDarkTheme()
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
        }
    SaltTheme(
        configs = SaltConfigs.default(isDarkTheme = dark, indication = indication),
        dynamicColors =
            SaltDynamicColors(
                light =
                    if (monetEnabled) SaltColors.defaultLight(highlight = accent)
                    else SaltColors.defaultLight(),
                dark =
                    if (monetEnabled) SaltColors.defaultDark(highlight = accent)
                    else SaltColors.defaultDark(),
            ),
        basicScreenStyle = BasicScreenStyle.default(
            titleBarBackdropType = when (LocalUiAppearance.current.saltTopBar) {
                SaltTopBarEffect.NONE -> BasicScreenStyle.TitleBarBackdropType.None
                SaltTopBarEffect.MASK -> BasicScreenStyle.TitleBarBackdropType.Mask
                SaltTopBarEffect.PROGRESSIVE -> BasicScreenStyle.TitleBarBackdropType.Progressive
            },
        ),
    ) {
        // 保持组合树结构稳定，避免切换 UiEngine 时重建下游页面并重置导航栈；是否启用由内部 enabled 控制。
        ProvideSaltSheetHost {
            SaltPopupMenuBackdrop { content() }
        }
    }
}
