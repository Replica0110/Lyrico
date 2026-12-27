package com.lonx.lyrico.ui.screens.settings.data

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.lonx.lyrico.platform.storage.DownloadsFileWriter
import com.lonx.lyrico.ui.navigation.AppNavigator
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.screens.settings.SettingsCategoryPage
import com.lonx.lyrico.ui.screens.settings.SettingsSection
import com.lonx.lyrico.ui.screens.settings.settingsViewModelWithEvents


@Composable
internal fun DataSettingsScreen(navigator: AppNavigator, target: String? = null) {
    val settingsViewModel = settingsViewModelWithEvents()
    val context = LocalContext.current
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

    SettingsCategoryPage(Setting.Data, target, navigator) {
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
            Link(Setting.Storage, navigator)
        }
    }
}
