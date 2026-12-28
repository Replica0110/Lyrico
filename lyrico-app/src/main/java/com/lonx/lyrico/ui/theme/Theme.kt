package com.lonx.lyrico.ui.theme

import android.os.Build
import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.settings.ThemeMode
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.effect.LocalUiAppearance
import com.lonx.lyrico.ui.components.effect.forPlatform
import org.koin.compose.koinInject
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 为共享控件提供两套调色板，控件按 [LocalUiEngine] 选择主题实现。 */
@Composable
fun LyricoTheme(
    uiEngine: UiEngine = UiEngine.MIUIX,
    colorMode: ThemeMode = ThemeMode.AUTO,
    keyColor: Color? = null,
    monetEnabled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val indication = ripple()
    val settings: SettingsRepository = koinInject()
    val appearance by settings.uiAppearance.collectAsStateWithLifecycle(initialValue = UiAppearanceSettings())
    CompositionLocalProvider(
        LocalUiEngine provides uiEngine,
        LocalUiAppearance provides appearance.forPlatform(Build.VERSION.SDK_INT),
    ) {
        LyricoMiuixTheme(colorMode, keyColor, monetEnabled) {
            val feedback = if (uiEngine == UiEngine.MIUIX) LocalIndication.current else indication
            LyricoSaltTheme(colorMode, MiuixTheme.colorScheme.primary, monetEnabled, indication) {
                CompositionLocalProvider(
                    LocalIndication provides feedback,
                    content = content,
                )
            }
        }
    }
}
