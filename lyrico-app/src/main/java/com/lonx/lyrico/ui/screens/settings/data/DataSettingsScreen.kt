package com.lonx.lyrico.ui.screens.settings.data

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.platform.storage.DownloadsFileWriter
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.screens.settings.SettingsPage
import com.lonx.lyrico.ui.screens.settings.settingsViewModelWithEvents
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.SettingsStorageDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator


@Composable
@Destination<RootGraph>(route = "settings_data")
fun DataSettingsScreen(navigator: DestinationsNavigator) {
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

    SettingsPage(
        engine = LocalUiEngine.current,
        initialized = settingsUiState.isInitialized,
        title = stringResource(R.string.settings_category_data),
        onBack = { navigator.popBackStack() },
    ) {
        item(key = "backup") {
            SectionTitle(text = stringResource(R.string.section_backup))
            Group {
                Action(
                    icon = LucideIcons.FileUp, tone = PreferenceIconTone.Appearance,
                    title = stringResource(R.string.export_config),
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
                    icon = LucideIcons.FileDown, tone = PreferenceIconTone.Tools,
                    title = stringResource(R.string.import_config),
                    onClick = {
                        importLauncher.launch(arrayOf("application/json"))
                    }
                )
            }
        }
        item(key = "storage") {
            SectionTitle(text = stringResource(R.string.settings_section_storage))
            Group {
                Action(
                    title = stringResource(R.string.storage_cache_title),
                    icon = LucideIcons.Database,
                    tone = PreferenceIconTone.Teal,
                    onClick = {
                        settingsViewModel.prepareCache { navigator.navigate(SettingsStorageDestination()) }
                    },
                )
            }
        }
    }
}
