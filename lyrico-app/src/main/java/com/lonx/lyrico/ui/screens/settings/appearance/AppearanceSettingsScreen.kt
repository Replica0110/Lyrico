package com.lonx.lyrico.ui.screens.settings.appearance

import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.data.settings.BottomBarStyle
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.settings.ThemeColor
import com.lonx.lyrico.data.settings.ThemeMode
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.effect.forPlatform
import com.lonx.lyrico.ui.components.effect.miuixFloatingBarEffects
import com.lonx.lyrico.ui.components.effect.miuixTopBarEffects
import com.lonx.lyrico.ui.components.effect.saltFloatingBarEffects
import com.lonx.lyrico.ui.components.effect.saltTopBarEffects
import com.lonx.lyrico.ui.components.effect.supportsMiuixGlass
import com.lonx.lyrico.ui.components.preference.PaletteOption
import com.lonx.lyrico.ui.navigation.AppNavigator
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.screens.settings.SettingsCategoryPage
import com.lonx.lyrico.ui.screens.settings.SettingsSection
import com.lonx.lyrico.ui.screens.settings.settingsViewModelWithEvents
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.lonx.lyrico.ui.theme.color
import com.lonx.lyrico.ui.theme.nameResId
import com.lonx.lyrico.ui.theme.systemAccentColor
import kotlinx.coroutines.launch
import org.koin.compose.koinInject


@Composable
internal fun AppearanceSettingsScreen(navigator: AppNavigator, target: String? = null) {
    val settingsViewModel = settingsViewModelWithEvents()
    val settingsUiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val uiEngine = LocalUiEngine.current
    val settingsRepository: SettingsRepository = koinInject()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themeMode = settingsUiState.themeMode
    val selectedThemeModeIndex = ThemeMode.entries.indexOf(themeMode).coerceAtLeast(0)
    val monetEnable = settingsUiState.monetEnable
    val currentKeyColor = settingsUiState.keyColor
    val appearance = settingsUiState.uiAppearance.forPlatform(Build.VERSION.SDK_INT)
    val bottomStyle = if (uiEngine == UiEngine.MIUIX) appearance.miuixBottomBar else appearance.saltBottomBar
    val monetVisibilityState = remember(settingsUiState.isInitialized) { MutableTransitionState(monetEnable) }
    LaunchedEffect(monetEnable) { monetVisibilityState.targetState = monetEnable }

    SettingsCategoryPage(Setting.Appearance, target, navigator, settingsUiState) {
        section(SettingsSection.General) {
            Choice(
                Setting.Engine,
                selectedIndex = uiEngine.ordinal,
                onSelectedIndexChange = { index ->
                    scope.launch { settingsRepository.saveUiEngine(UiEngine.entries[index]) }
                },
            )

            val configuration = LocalConfiguration.current
            var selectedLanguageTag by remember(configuration) {
                mutableStateOf(
                    AppCompatDelegate.getApplicationLocales()[0]?.toLanguageTag().orEmpty()
                )
            }
            Choice(
                Setting.Language,
                selectedIndex = AppLanguage.entries.indexOfFirst {
                    it.languageTag == selectedLanguageTag
                }.coerceAtLeast(0),
                onSelectedIndexChange = { index ->
                    selectedLanguageTag = AppLanguage.entries[index].languageTag
                    AppCompatDelegate.setApplicationLocales(
                        LocaleListCompat.forLanguageTags(selectedLanguageTag)
                    )
                }
            )
        }
        section(SettingsSection.Theme) {
            Choice(
                Setting.Mode,
                selectedIndex = selectedThemeModeIndex,
                onSelectedIndexChange = { index ->
                    settingsViewModel.setThemeMode(ThemeMode.entries[index])
                }
            )

            Toggle(
                Setting.Monet,
                checked = monetEnable,
                onCheckedChange = settingsViewModel::setMonetEnable
            )
            AnimatedVisibility(visibleState = monetVisibilityState) {
                val currentSelectedIndex = ThemeColor.entries.indexOf(currentKeyColor).let {
                    if (it == -1) 0 else it
                }
                val options = ThemeColor.entries.map { keyColor ->
                    PaletteOption(
                        title = stringResource(keyColor.nameResId),
                        color = keyColor.color ?: systemAccentColor(context),
                    )
                }

                Spinner(
                    Setting.KeyColor,
                    items = options,
                    selectedIndex = currentSelectedIndex,
                    onSelectedIndexChange = {
                        val selectedKeyColor = ThemeColor.entries[it]
                        settingsViewModel.setKeyColor(selectedKeyColor)
                    }
                )
            }
        }
        section(SettingsSection.Interface) {
            if (uiEngine == UiEngine.MIUIX) {
                if (supportsMiuixGlass(Build.VERSION.SDK_INT)) {
                    Toggle(
                        Setting.MiuixGlass,
                        checked = appearance.miuixGlass,
                        onCheckedChange = { enabled ->
                            settingsViewModel.updateUiAppearance { it.copy(miuixGlass = enabled) }
                        },
                    )
                }
                val effects = miuixTopBarEffects(Build.VERSION.SDK_INT)
                Choice(
                    Setting.TopEffect,
                    selectedIndex = effects.indexOf(appearance.miuixTopBar),
                    enabled = appearance.miuixGlass,
                    onSelectedIndexChange = { index ->
                        settingsViewModel.updateUiAppearance { it.copy(miuixTopBar = effects[index]) }
                    },
                )
            } else {
                val effects = saltTopBarEffects(Build.VERSION.SDK_INT)
                Choice(
                    Setting.TopEffect,
                    selectedIndex = effects.indexOf(appearance.saltTopBar),
                    enabled = effects.size > 1,
                    onSelectedIndexChange = { index ->
                        settingsViewModel.updateUiAppearance { it.copy(saltTopBar = effects[index]) }
                    },
                )
            }
            Choice(
                Setting.BottomStyle,
                selectedIndex = BottomBarStyle.entries.indexOf(bottomStyle),
                onSelectedIndexChange = { index ->
                    settingsViewModel.updateUiAppearance {
                        if (uiEngine == UiEngine.MIUIX) it.copy(miuixBottomBar = BottomBarStyle.entries[index])
                        else it.copy(saltBottomBar = BottomBarStyle.entries[index])
                    }
                },
            )
            if (bottomStyle == BottomBarStyle.FLOATING) {
                if (uiEngine == UiEngine.MIUIX) {
                    val effects = miuixFloatingBarEffects(Build.VERSION.SDK_INT)
                    Choice(
                        Setting.FloatingEffect,
                        selectedIndex = effects.indexOf(appearance.miuixFloatingBar),
                        enabled = appearance.miuixGlass,
                        onSelectedIndexChange = { index ->
                            settingsViewModel.updateUiAppearance { it.copy(miuixFloatingBar = effects[index]) }
                        },
                    )
                } else {
                    val effects = saltFloatingBarEffects(Build.VERSION.SDK_INT)
                    Choice(
                        Setting.FloatingEffect,
                        selectedIndex = effects.indexOf(appearance.saltFloatingBar),
                        enabled = effects.size > 1,
                        onSelectedIndexChange = { index ->
                            settingsViewModel.updateUiAppearance { it.copy(saltFloatingBar = effects[index]) }
                        },
                    )
                }
            }
        }
    }
}
