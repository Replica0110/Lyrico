package com.lonx.lyrico.ui.screens.plugin

import androidx.compose.runtime.Composable
import com.lonx.lyrico.data.db.entity.SourcePluginEntity
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.plugin.distribution.PluginUpdateState
import com.lonx.lyrico.ui.theme.LocalUiEngine


@Composable
internal fun PluginListItem(
    plugin: SourcePluginEntity,
    compact: Boolean,
    enabled: Boolean,
    update: PluginUpdateState?,
    onUpdate: () -> Unit,
    onCancelUpdate: () -> Unit,
    onUninstall: () -> Unit,
    onRename: () -> Unit,
    onCheckChanged: (Boolean) -> Unit,
    onConfig: () -> Unit,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier
) {
    if (LocalUiEngine.current == UiEngine.SALT) {
        PluginListItemSalt(
            plugin, compact, enabled, update, onUpdate, onCancelUpdate,
            onUninstall, onRename, onCheckChanged, onConfig, modifier
        )
    } else {
        PluginListItemMiuix(
            plugin, compact, enabled, update, onUpdate, onCancelUpdate,
            onUninstall, onRename, onCheckChanged, onConfig, modifier
        )
    }
}

@Composable
internal fun pluginUpdateActionText(update: PluginUpdateState?): String = when (update?.phase) {
    PluginUpdateState.Phase.DOWNLOADING -> "${update.percent}%"
    PluginUpdateState.Phase.INSTALLING -> androidx.compose.ui.res.stringResource(com.lonx.lyrico.R.string.plugin_online_installing)
    PluginUpdateState.Phase.FAILED -> androidx.compose.ui.res.stringResource(com.lonx.lyrico.R.string.plugin_online_retry)
    else -> androidx.compose.ui.res.stringResource(com.lonx.lyrico.R.string.plugin_update)
}
