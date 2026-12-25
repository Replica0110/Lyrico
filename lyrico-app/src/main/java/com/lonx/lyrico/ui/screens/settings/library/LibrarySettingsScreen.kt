package com.lonx.lyrico.ui.screens.settings.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.platform.storage.AllFilesAccess
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.screens.settings.SettingsCategoryPage
import com.lonx.lyrico.ui.screens.settings.SettingsSection
import com.lonx.lyrico.ui.screens.settings.settingsViewModelWithEvents
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator


@Composable
@Destination<RootGraph>(route = "settings_library")
fun LibrarySettingsScreen(navigator: DestinationsNavigator, target: String? = null) {
    val settingsViewModel = settingsViewModelWithEvents()
    val settingsUiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val allFilesAccessGranted by settingsViewModel.allFilesAccessGranted.collectAsStateWithLifecycle()
    val ignoreShortAudio = settingsUiState.ignoreShortAudio
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        settingsViewModel.refreshDefaultPlayerInfo()
        settingsViewModel.refreshAllFilesAccess()
    }

    SettingsCategoryPage(Setting.Library, target, navigator, settingsUiState) {
        section(SettingsSection.Folders) {
            Link(Setting.Folders, navigator)
            if (AllFilesAccess.isSupported) {
                Action(
                    Setting.AllFiles,
                    value = stringResource(
                        if (allFilesAccessGranted) R.string.all_files_access_granted
                        else R.string.all_files_access_not_granted
                    ),
                    onClick = settingsViewModel::openAllFilesAccessSettings,
                )
            }
            Toggle(
                Setting.ShortAudio,
                checked = ignoreShortAudio,
                onCheckedChange = { settingsViewModel.setIgnoreShortAudio(it) }
            )
            Toggle(
                Setting.LyricIndex,
                checked = settingsUiState.lyricIndexEnabled,
                onCheckedChange = { settingsViewModel.setLyricIndexEnabled(it) }
            )
        }
        section(SettingsSection.Artists) {
            Link(Setting.ArtistSplit, navigator)
            Link(Setting.ArtistPosters, navigator)
        }
        section(SettingsSection.Playback) {
            DefaultPlayerSetting(
                selected = settingsUiState.defaultPlayerComponent,
                selectedLabel = settingsUiState.defaultPlayerLabel,
                onSelect = settingsViewModel::setDefaultPlayerComponent,
            )
        }
    }
}
