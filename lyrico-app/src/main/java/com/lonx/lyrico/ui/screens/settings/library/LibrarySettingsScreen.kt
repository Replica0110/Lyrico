package com.lonx.lyrico.ui.screens.settings.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.platform.storage.AllFilesAccess
import com.lonx.lyrico.ui.navigation.AppNavigator
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.screens.settings.SettingsCategoryPage
import com.lonx.lyrico.ui.screens.settings.SettingsSection
import com.lonx.lyrico.ui.screens.settings.settingsViewModelWithEvents


@Composable
internal fun LibrarySettingsScreen(navigator: AppNavigator, target: String? = null) {
    val settingsViewModel = settingsViewModelWithEvents()
    val settingsUiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val allFilesAccessGranted by settingsViewModel.allFilesAccessGranted.collectAsStateWithLifecycle()
    val player by settingsViewModel.defaultPlayer.collectAsStateWithLifecycle(
        initialValue = null,
        minActiveState = Lifecycle.State.RESUMED,
    )
    val ignoreShortAudio = settingsUiState.ignoreShortAudio
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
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
                player = player,
                onSelect = settingsViewModel::setDefaultPlayerComponent,
            )
        }
    }
}
