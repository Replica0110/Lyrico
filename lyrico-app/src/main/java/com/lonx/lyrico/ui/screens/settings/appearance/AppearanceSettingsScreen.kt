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
import com.lonx.lyrico.R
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
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.screens.settings.PaletteOption
import com.lonx.lyrico.ui.screens.settings.SettingsPage
import com.lonx.lyrico.ui.screens.settings.settingsViewModelWithEvents
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.lonx.lyrico.ui.theme.color
import com.lonx.lyrico.ui.theme.nameResId
import com.lonx.lyrico.ui.theme.systemAccentColor
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch
import org.koin.compose.koinInject


@Composable
@Destination<RootGraph>(route = "settings_appearance")
fun AppearanceSettingsScreen(navigator: DestinationsNavigator) {
    val settingsViewModel = settingsViewModelWithEvents()
    val settingsUiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val uiEngine = LocalUiEngine.current
    val settingsRepository: SettingsRepository = koinInject()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themeMode = settingsUiState.themeMode
    val themeModeItems = ThemeMode.entries.map { stringResource(it.labelRes) }
    val selectedThemeModeIndex = ThemeMode.entries.indexOf(themeMode).coerceAtLeast(0)
    val monetEnable = settingsUiState.monetEnable
    val currentKeyColor = settingsUiState.keyColor
    val appearance = settingsUiState.uiAppearance.forPlatform(Build.VERSION.SDK_INT)
    val bottomStyle = if (uiEngine == UiEngine.MIUIX) appearance.miuixBottomBar else appearance.saltBottomBar
    val monetVisibilityState = remember(settingsUiState.isInitialized) { MutableTransitionState(monetEnable) }
    LaunchedEffect(monetEnable) { monetVisibilityState.targetState = monetEnable }

    SettingsPage(
        engine = LocalUiEngine.current,
        initialized = settingsUiState.isInitialized,
        title = stringResource(R.string.settings_category_appearance),
        onBack = { navigator.popBackStack() },
    ) {
        item(key = "general") {
            SectionTitle(text = stringResource(R.string.settings_section_general))
            Group {
                Choice(
                    icon = LucideIcons.SwatchBook, tone = PreferenceIconTone.Appearance,
                    title = stringResource(R.string.ui_engine),
                    items = listOf(stringResource(R.string.ui_engine_miuix), stringResource(R.string.ui_engine_salt)),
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
                    icon = LucideIcons.Languages, tone = PreferenceIconTone.Tools,
                    title = stringResource(R.string.app_language),
                    items = AppLanguage.entries.map { stringResource(it.labelRes) },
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
        }
        item(key = "theme") {
            SectionTitle(text = stringResource(R.string.settings_section_theme))
            Group {
                Choice(
                    icon = LucideIcons.Moon, tone = PreferenceIconTone.Library,
                    title = stringResource(R.string.theme_mode),
                    items = themeModeItems,
                    selectedIndex = selectedThemeModeIndex,
                    onSelectedIndexChange = { index ->
                        settingsViewModel.setThemeMode(ThemeMode.entries[index])
                    }
                )

                Toggle(
                    icon = LucideIcons.Palette, tone = PreferenceIconTone.Orange,
                    title = stringResource(R.string.monet),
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
                        items = options,
                        selectedIndex = currentSelectedIndex,
                        icon = LucideIcons.Pipette, tone = PreferenceIconTone.Appearance,
                        title = stringResource(R.string.key_color),
                        onSelectedIndexChange = {
                            val selectedKeyColor = ThemeColor.entries[it]
                            settingsViewModel.setKeyColor(selectedKeyColor)
                        }
                    )
                }
            }
        }
        item(key = "interface") {
            SectionTitle(text = stringResource(R.string.settings_section_interface))
            Group {
                if (uiEngine == UiEngine.MIUIX) {
                    val effects = miuixTopBarEffects(Build.VERSION.SDK_INT)
                    Choice(
                        icon = LucideIcons.Blend, tone = PreferenceIconTone.Lyrics,
                        title = stringResource(R.string.top_bar_effect),
                        items = effects.map { stringResource(it.labelRes) },
                        selectedIndex = effects.indexOf(appearance.miuixTopBar),
                        enabled = effects.size > 1,
                        onSelectedIndexChange = { index ->
                            settingsViewModel.updateUiAppearance { it.copy(miuixTopBar = effects[index]) }
                        },
                    )
                } else {
                    val effects = saltTopBarEffects(Build.VERSION.SDK_INT)
                    Choice(
                        icon = LucideIcons.Blend, tone = PreferenceIconTone.Lyrics,
                        title = stringResource(R.string.top_bar_effect),
                        items = effects.map { stringResource(it.labelRes) },
                        selectedIndex = effects.indexOf(appearance.saltTopBar),
                        enabled = effects.size > 1,
                        onSelectedIndexChange = { index ->
                            settingsViewModel.updateUiAppearance { it.copy(saltTopBar = effects[index]) }
                        },
                    )
                }
                Choice(
                    icon = LucideIcons.PanelBottom, tone = PreferenceIconTone.Pink,
                    title = stringResource(R.string.bottom_bar_style),
                    items = BottomBarStyle.entries.map { stringResource(it.labelRes) },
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
                            icon = LucideIcons.Layers, tone = PreferenceIconTone.Tools,
                            title = stringResource(R.string.floating_bar_effect),
                            items = effects.map { stringResource(it.labelRes) },
                            selectedIndex = effects.indexOf(appearance.miuixFloatingBar),
                            enabled = effects.size > 1,
                            onSelectedIndexChange = { index ->
                                settingsViewModel.updateUiAppearance { it.copy(miuixFloatingBar = effects[index]) }
                            },
                        )
                    } else {
                        val effects = saltFloatingBarEffects(Build.VERSION.SDK_INT)
                        Choice(
                            icon = LucideIcons.Layers, tone = PreferenceIconTone.Tools,
                            title = stringResource(R.string.floating_bar_effect),
                            items = effects.map { stringResource(it.labelRes) },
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
}
