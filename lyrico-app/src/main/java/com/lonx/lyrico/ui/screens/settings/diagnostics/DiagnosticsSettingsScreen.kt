package com.lonx.lyrico.ui.screens.settings.diagnostics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.screens.settings.SettingsCategoryPage
import com.lonx.lyrico.ui.screens.settings.SettingsSection
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.androidx.compose.koinViewModel


@Composable
@Destination<RootGraph>(route = "settings_diagnostics")
fun DiagnosticsSettingsScreen(navigator: DestinationsNavigator, target: String? = null) {
    val viewModel: DiagnosticsSettingsViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val messages = LocalTopMessages.current
    var pendingAction by remember { mutableStateOf<LibraryMaintenanceAction?>(null) }
    var showConfirmation by remember { mutableStateOf(false) }
    val canRun = uiState.runningAction == null

    LaunchedEffect(uiState.result) {
        uiState.result?.let { result ->
            val message = when (result.action) {
                LibraryMaintenanceAction.REBUILD_INDEXES -> if (result.succeeded) {
                    R.string.library_indexes_rebuilt
                } else {
                    R.string.library_indexes_rebuild_failed
                }
                LibraryMaintenanceAction.RESET_LIBRARY -> if (result.succeeded) {
                    R.string.library_cleared
                } else {
                    R.string.library_clear_failed
                }
            }
            messages.show(context.getString(message), if (result.succeeded) MessageKind.Success else MessageKind.Error)
            viewModel.clearResult()
        }
    }

    SettingsCategoryPage(Setting.Diagnostics, target, navigator) {
        section(SettingsSection.Diagnostics) {
            Link(Setting.Logs, navigator)
            Link(Setting.Reproduction, navigator)
        }
        section(SettingsSection.Maintenance) {
            Action(
                Setting.RebuildIndexes,
                title = stringResource(
                    if (uiState.runningAction == LibraryMaintenanceAction.REBUILD_INDEXES) {
                        R.string.library_indexes_rebuilding
                    } else {
                        Setting.RebuildIndexes.title
                    }
                ),
                enabled = canRun,
                onClick = {
                    pendingAction = LibraryMaintenanceAction.REBUILD_INDEXES
                    showConfirmation = true
                },
            )
            Action(
                Setting.ResetLibrary,
                title = stringResource(
                    if (uiState.runningAction == LibraryMaintenanceAction.RESET_LIBRARY) {
                        R.string.library_resetting
                    } else {
                        Setting.ResetLibrary.title
                    }
                ),
                enabled = canRun,
                onClick = {
                    pendingAction = LibraryMaintenanceAction.RESET_LIBRARY
                    showConfirmation = true
                },
            )
        }
    }

    val reset = pendingAction == LibraryMaintenanceAction.RESET_LIBRARY
    YesNoDialog(
        show = showConfirmation,
        title = stringResource(if (reset) R.string.clear_songs else R.string.rebuild_library_indexes),
        summary = stringResource(
            if (reset) R.string.reset_library_confirmation else R.string.rebuild_library_indexes_confirmation
        ),
        onDismissRequest = { showConfirmation = false },
        onDismissFinished = { if (!showConfirmation) pendingAction = null },
        confirmEnabled = canRun,
        dismissOnConfirm = false,
        onConfirm = {
            pendingAction?.let(viewModel::perform)
            showConfirmation = false
        },
    )
}
