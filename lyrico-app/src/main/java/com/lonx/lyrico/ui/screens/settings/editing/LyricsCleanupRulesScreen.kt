package com.lonx.lyrico.ui.screens.settings.editing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.ui.navigation.AppNavigator
import com.lonx.lyrico.ui.screens.settings.RuleGroup
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.screens.settings.SettingsCategoryPage
import com.lonx.lyrico.ui.screens.settings.SettingsViewModel
import com.lonx.lyrico.ui.screens.settings.ruleSection
import org.koin.androidx.compose.koinViewModel

@Composable
internal fun LyricsCleanupRulesScreen(navigator: AppNavigator, target: String? = null) {
    val viewModel: SettingsViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsCategoryPage(Setting.Cleanup, target, navigator, uiState) {
        ruleSection(RuleGroup.LyricsCleanup, uiState.lyricsCleanupRules, viewModel::updateLyricsCleanupRules)
    }
}
