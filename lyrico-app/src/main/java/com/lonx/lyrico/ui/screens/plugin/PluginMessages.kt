package com.lonx.lyrico.ui.screens.plugin

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.components.message.TopMessage
import com.lonx.lyrico.ui.components.message.TopMessageHandle
import com.lonx.lyrico.ui.components.message.diagnosticMessage
import kotlinx.coroutines.delay

@Composable
internal fun PluginMessages(state: PluginUiState, consume: (Long) -> Unit) {
    val messages = LocalTopMessages.current
    for ((id, event) in state.messages) {
        key(messages, id) {
            val text = event.localizedText()
            var progress by remember { mutableStateOf<TopMessageHandle?>(null) }
            DisposableEffect(Unit) {
                onDispose { progress?.dismiss() }
            }
            LaunchedEffect(event) {
                val message = event.feedback(text)
                if (message.kind == MessageKind.Progress) {
                    delay(250)
                    progress = messages.show(message)
                } else {
                    if (progress?.update(message) != true) messages.show(message)
                    progress = null
                    consume(id)
                }
            }
        }
    }
}

internal fun PluginMessage.feedback(text: String): TopMessage = when (this) {
    is PluginMessage.Failure -> diagnosticMessage(text)
    is PluginMessage.UpdateResult -> if (error == null) TopMessage(text, MessageKind.Success)
        else diagnosticMessage(text)
    is PluginMessage.UpdateCheck -> when {
        failures > 0 -> TopMessage(text, MessageKind.Error)
        count > 0 -> TopMessage(text, icon = LucideIcons.CloudDownload, durationMillis = 4500L)
        else -> TopMessage(text, MessageKind.Success)
    }
    PluginMessage.Status.INSTALLED, PluginMessage.Status.DELETED, PluginMessage.Status.NAME_SAVED ->
        TopMessage(text, MessageKind.Success)
    PluginMessage.Status.PACKAGE_SCANNED -> TopMessage(text, icon = LucideIcons.Plug, durationMillis = 1800L)
    PluginMessage.Status.TIMED_OUT, PluginMessage.Status.CANNOT_OPEN_FILE,
    PluginMessage.Status.NO_INSTALLABLE_PLUGIN -> TopMessage(text, MessageKind.Error)
    PluginMessage.Status.WORKING, PluginMessage.Status.CHECKING_UPDATES -> TopMessage(text, MessageKind.Progress)
    PluginMessage.Status.NO_PENDING_IMPORT, PluginMessage.Status.NO_SELECTION, PluginMessage.Status.BUSY,
    PluginMessage.Status.CATALOG_CHANGED -> TopMessage(text, icon = LucideIcons.Info)
}

@Composable
private fun PluginMessage.localizedText(): String = when (this) {
    is PluginMessage.UpdateResult -> if (error == null)
        stringResource(R.string.plugin_update_succeeded, name, version)
    else stringResource(R.string.plugin_update_failed, name, error)
    is PluginMessage.UpdateCheck -> when {
        failures > 0 -> stringResource(R.string.plugin_check_failed, failures)
        count > 0 -> stringResource(R.string.plugin_check_available, count)
        else -> stringResource(R.string.plugin_check_latest)
    }
    is PluginMessage.Failure -> stringResource(R.string.plugin_action_failed, reason)
    is PluginMessage.Status -> stringResource(when (this) {
        PluginMessage.Status.PACKAGE_SCANNED -> R.string.plugin_action_scanned
        PluginMessage.Status.INSTALLED -> R.string.plugin_action_imported
        PluginMessage.Status.DELETED -> R.string.plugin_action_deleted
        PluginMessage.Status.NAME_SAVED -> R.string.plugin_action_name_saved
        PluginMessage.Status.NO_PENDING_IMPORT -> R.string.plugin_action_no_pending
        PluginMessage.Status.NO_SELECTION -> R.string.plugin_action_no_selection
        PluginMessage.Status.BUSY -> R.string.plugin_action_busy
        PluginMessage.Status.WORKING -> R.string.plugin_action_working
        PluginMessage.Status.CHECKING_UPDATES -> R.string.update_checking
        PluginMessage.Status.TIMED_OUT -> R.string.plugin_action_timeout
        PluginMessage.Status.CANNOT_OPEN_FILE -> R.string.plugin_action_cannot_open
        PluginMessage.Status.NO_INSTALLABLE_PLUGIN -> R.string.plugin_action_none_installable
        PluginMessage.Status.CATALOG_CHANGED -> R.string.plugin_catalog_changed
    })
}
