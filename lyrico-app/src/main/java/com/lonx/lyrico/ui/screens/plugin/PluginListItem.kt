package com.lonx.lyrico.ui.screens.plugin

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.entity.SourcePluginEntity
import com.lonx.lyrico.data.db.entity.displayName
import com.lonx.lyrico.data.db.entity.displaySourceTypes
import com.lonx.lyrico.data.plugin.displaySourceTypes
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.plugin.distribution.PluginUpdateState
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.button.PillButtonSize
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.plugin.PluginIcon
import com.lonx.lyrico.ui.components.plugin.labelRes
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.lonx.lyrico.ui.theme.isDarkTheme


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
