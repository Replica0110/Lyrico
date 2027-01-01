package com.lonx.lyrico.ui.screens.settings.data

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.platform.storage.DownloadsFileWriter
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.components.message.TopMessage
import com.lonx.lyrico.ui.components.message.TopMessageHandle
import com.lonx.lyrico.ui.navigation.AppNavigator
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.screens.settings.SettingsCategoryPage
import com.lonx.lyrico.ui.screens.settings.SettingsSection
import com.lonx.lyrico.ui.screens.settings.settingsViewModelWithEvents
import org.koin.androidx.compose.koinViewModel


@Composable
internal fun DataSettingsScreen(navigator: AppNavigator, target: String? = null) {
    val settingsViewModel = settingsViewModelWithEvents()
    val webDav: WebDavBackupViewModel = koinViewModel()
    val status = webDav.status
    val context = LocalContext.current
    var showAccount by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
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
                        exportLauncher.launch("lyrico_settings_backup_${currentTime}.zip")
                    }
                }
            )
            Action(
                Setting.Import,
                onClick = {
                    importLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/json"))
                }
            )
        }
        section(SettingsSection.WebDav) {
            Action(
                Setting.DavAccount,
                summary = when {
                    status.storageError -> stringResource(R.string.dav_storage_error)
                    status.serverUrl.isNotEmpty() -> status.serverUrl.removeSuffix("/")
                    else -> null
                },
                enabled = !status.busy,
            ) { showAccount = true }
            val enabled = !status.busy && !status.storageError && status.serverUrl.isNotEmpty()
            Action(Setting.CloudBackup, enabled = enabled, onClick = webDav::backup)
            Action(Setting.CloudRestore, enabled = enabled, onClick = webDav::download)
        }
        section(SettingsSection.Storage) {
            Link(Setting.Storage, navigator)
        }
    }

    WebDavAccountSheet(
        show = showAccount,
        status = status,
        onDismiss = { showAccount = false },
        onTest = webDav::testConnection,
        onConnect = { webDav.connect(it) { showAccount = false } },
        onRemove = webDav::removeAccount,
    )
    YesNoDialog(
        show = webDav.prompt is BackupPrompt.Overwrite,
        title = stringResource(R.string.dav_overwrite),
        summary = stringResource(R.string.dav_overwrite_hint),
        confirmText = stringResource(R.string.dav_replace),
        dismissOnConfirm = false,
        onDismissRequest = webDav::dismissPrompt,
        onConfirm = webDav::confirmOverwrite,
    )
    YesNoDialog(
        show = webDav.prompt is BackupPrompt.Restore,
        title = stringResource(R.string.dav_restore),
        summary = stringResource(R.string.dav_restore_hint),
        confirmText = stringResource(R.string.dav_apply),
        dismissOnConfirm = false,
        onDismissRequest = webDav::dismissPrompt,
        onConfirm = webDav::restore,
    )
    BackupMessages(webDav)
}

@Composable
private fun BackupMessages(webDav: WebDavBackupViewModel) {
    val context = LocalContext.current
    val messages = LocalTopMessages.current
    val notice = webDav.notice
    var progress by remember(messages) { mutableStateOf<TopMessageHandle?>(null) }
    DisposableEffect(messages) {
        onDispose { progress?.dismiss() }
    }
    LaunchedEffect(messages, notice) {
        val previous = progress
        progress = null
        if (notice == null) {
            previous?.dismiss()
            return@LaunchedEffect
        }
        val message = TopMessage(context.getString(notice.text), notice.kind)
        val handle = if (previous?.update(message) == true) previous else messages.show(message)
        if (notice.kind == MessageKind.Progress) progress = handle else webDav.consumeNotice(notice)
    }
}
