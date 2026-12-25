package com.lonx.lyrico.ui.screens.settings.data

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.platform.storage.DownloadsFileWriter
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.screens.settings.SettingsCategoryPage
import com.lonx.lyrico.ui.screens.settings.SettingsSection
import com.lonx.lyrico.ui.screens.settings.settingsViewModelWithEvents
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator


@Composable
@Destination<RootGraph>(route = "settings_data")
fun DataSettingsScreen(navigator: DestinationsNavigator, target: String? = null) {
    val settingsViewModel = settingsViewModelWithEvents()
    val settingsUiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LifecycleResumeEffect(settingsViewModel) {
        settingsViewModel.refreshCache()
        onPauseOrDispose { }
    }
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { settingsViewModel.exportSettings(context, it) }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { settingsViewModel.importSettings(context, it) }
    }

    SettingsCategoryPage(Setting.Data, target, navigator, settingsUiState) {
        section(SettingsSection.Backup) {
            Action(
                Setting.Export,
                onClick = {
                    val currentTime = System.currentTimeMillis()
                    if (DownloadsFileWriter.canWrite(context)) {
                        settingsViewModel.exportSettings(context)
                    } else {
                        exportLauncher.launch("lyrico_settings_backup_${currentTime}.json")
                    }
                }
            )
            Action(
                Setting.Import,
                onClick = {
                    importLauncher.launch(arrayOf("application/json"))
                }
            )
        }
        section(SettingsSection.Storage) {
            Action(
                Setting.Storage,
                onClick = {
                    settingsViewModel.prepareCache { navigator.navigate(Setting.Storage.direction()) }
                },
            )
        }
    }
}
