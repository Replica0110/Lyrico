@file:OptIn(
    com.moriafly.salt.ui.UnstableSaltUiApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
)

package com.lonx.lyrico.ui.screens.plugin

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.entity.SourcePluginEntity
import com.lonx.lyrico.data.db.entity.displayName
import com.lonx.lyrico.data.db.entity.displaySourceTypes
import com.lonx.lyrico.plugin.distribution.PluginUpdateState
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.button.PillButtonSize
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.plugin.PluginIcon
import com.lonx.lyrico.ui.components.plugin.labelRes
import com.moriafly.salt.ui.Card
import com.moriafly.salt.ui.Icon
import com.moriafly.salt.ui.ItemDivider
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Switcher
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.innerPadding


@Composable
internal fun PluginListItemSalt(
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
    modifier: Modifier = Modifier
) {
    if (compact) {
        CompactPluginListItemSalt(update, onUpdate, onCancelUpdate, plugin, enabled, onUninstall, onRename, onCheckChanged, onConfig, modifier)
        return
    }
    val actionStyle = PillButtonDefaults.style(PillButtonSize.Medium)
    val actionColors = PillButtonDefaults.colors(
        contentColor = SaltTheme.colors.text,
        containerColor = SaltTheme.colors.text.copy(alpha = 0.08f)
    )
    val dangerColors = PillButtonDefaults.colors(
        contentColor = SaltTheme.colors.error,
        containerColor = SaltTheme.colors.error.copy(alpha = 0.12f)
    )
    val pluginName = plugin.displayName
    val pluginTypeText = plugin.displaySourceTypes.map { stringResource(it.labelRes()) }.joinToString(" / ")
    val hasDescription = plugin.description.isNotBlank()
    var expanded by rememberSaveable(plugin.id) { mutableStateOf(false) }
    Card(modifier = modifier) {
        Column(Modifier.fillMaxWidth().then(if (hasDescription) Modifier.clickable { expanded = !expanded } else Modifier)) {
            Row(Modifier.fillMaxWidth().innerPadding(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                PluginIcon(plugin.iconPath, pluginName, size = 40.dp)
                Column(Modifier.weight(1f)) {
                    Text(pluginName, style = SaltTheme.textStyles.main, fontWeight = FontWeight.Medium,
                        color = SaltTheme.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false))
                    SaltPluginSubText(pluginTypeText)
                    SaltPluginSubText(stringResource(R.string.plugin_version_with_value, plugin.versionName), Modifier.padding(top = 2.dp))
                    SaltPluginSubText(stringResource(R.string.plugin_api_versions_with_value, plugin.apiVersion, plugin.minHostApiVersion))
                    SaltPluginSubText(stringResource(R.string.plugin_author_with_value, plugin.author))
                }
                Switcher(state = enabled, onChange = { if (it != enabled) onCheckChanged(it) })
            }
            if (hasDescription) {
                Box(Modifier.innerPadding(vertical = false).animateContentSize(
                    animationSpec = androidx.compose.animation.core.tween(250, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                )) {
                    Text(plugin.description, style = SaltTheme.textStyles.sub, color = SaltTheme.colors.subText,
                        overflow = if (expanded) TextOverflow.Clip else TextOverflow.Ellipsis,
                        maxLines = if (expanded) Int.MAX_VALUE else 3)
                }
            }
            // 分割线和上面的描述拉开距离，否则贴着文字。
            ItemDivider(Modifier.padding(top = 8.dp))
            Row(Modifier.fillMaxWidth().innerPadding(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PluginActionButtonSalt(R.string.plugin_config, LucideIcons.Settings, onConfig, actionStyle, actionColors, 18.dp)
                    PluginActionButtonSalt(R.string.plugin_custom_name, LucideIcons.Pencil, onRename, actionStyle, actionColors, 18.dp)
                    if (update != null) PillButton(
                        text = pluginUpdateActionText(update),
                        onClick = if (update.isDownloading) onCancelUpdate else onUpdate,
                        enabled = !update.isInstalling, style = actionStyle, colors = actionColors,
                        leading = {
                            Icon(
                                painter = androidx.compose.ui.graphics.vector.rememberVectorPainter(
                                    if (update.isDownloading) LucideIcons.Close else LucideIcons.Download
                                ), contentDescription = null, modifier = Modifier.size(18.dp),
                                tint = actionColors.contentColor(false, !update.isInstalling)
                            )
                        }
                    )
                }
                PluginActionButtonSalt(R.string.plugin_uninstall, LucideIcons.Trash, onUninstall, actionStyle, dangerColors, 18.dp)
            }
        }
    }
}

@Composable
private fun CompactPluginListItemSalt(
    update: PluginUpdateState?, onUpdate: () -> Unit, onCancelUpdate: () -> Unit,
    plugin: SourcePluginEntity, enabled: Boolean, onUninstall: () -> Unit, onRename: () -> Unit,
    onCheckChanged: (Boolean) -> Unit, onConfig: () -> Unit, modifier: Modifier = Modifier
) {
    val pluginName = plugin.displayName
    val versionText = if (update?.isDownloading == true) "${plugin.versionName} · ${update.percent}%" else plugin.versionName
    val pluginTypeText = plugin.displaySourceTypes.map { stringResource(it.labelRes()) }.joinToString(" / ")
    val actionStyle = PillButtonDefaults.style(PillButtonSize.Small).copy(
        height = 30.dp, iconOnlyPadding = PaddingValues(6.dp)
    )
    val actionColors = PillButtonDefaults.colors(
        contentColor = SaltTheme.colors.text,
        containerColor = SaltTheme.colors.text.copy(alpha = 0.08f)
    )
    val dangerColors = PillButtonDefaults.colors(
        contentColor = SaltTheme.colors.error,
        containerColor = SaltTheme.colors.error.copy(alpha = 0.12f)
    )
    Card(modifier = modifier) {
        Row(Modifier.fillMaxWidth().innerPadding(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            PluginIcon(plugin.iconPath, pluginName, size = 36.dp)
            Column(Modifier.weight(1f)) {
                Text(pluginName, style = SaltTheme.textStyles.main, fontWeight = FontWeight.Medium,
                    color = SaltTheme.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                SaltPluginSubText(pluginTypeText)
                SaltPluginSubText(stringResource(R.string.plugin_version_with_value, versionText))
                SaltPluginSubText(stringResource(R.string.plugin_api_versions_with_value, plugin.apiVersion, plugin.minHostApiVersion))
            }
            Switcher(state = enabled, onChange = { if (it != enabled) onCheckChanged(it) })
        }
        Row(
            // 底部留出与卡片边缘的距离，操作按钮保持紧凑。
            modifier = Modifier.fillMaxWidth().innerPadding(vertical = false).padding(top = 4.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.weight(1f))
            if (update != null) PillButton(
                text = pluginUpdateActionText(update), onClick = if (update.isDownloading) onCancelUpdate else onUpdate,
                enabled = !update.isInstalling, showText = false, style = actionStyle, colors = actionColors,
                leading = {
                    Icon(
                        painter = androidx.compose.ui.graphics.vector.rememberVectorPainter(
                            if (update.isDownloading) LucideIcons.Close else LucideIcons.Download
                        ), contentDescription = pluginUpdateActionText(update), modifier = Modifier.size(18.dp),
                        tint = actionColors.contentColor(false, !update.isInstalling)
                    )
                }
            )
            PluginActionButtonSalt(R.string.plugin_config, LucideIcons.Settings, onConfig, actionStyle, actionColors, 18.dp, true)
            PluginActionButtonSalt(R.string.plugin_custom_name, LucideIcons.Pencil, onRename, actionStyle, actionColors, 18.dp, true)
            PluginActionButtonSalt(R.string.plugin_uninstall, LucideIcons.Trash, onUninstall, actionStyle, dangerColors, 18.dp, true)
        }
    }
}

@Composable
private fun SaltPluginSubText(text: String, modifier: Modifier = Modifier) {
    Text(text, style = SaltTheme.textStyles.sub, color = SaltTheme.colors.subText,
        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = modifier)
}

@Composable
private fun PluginActionButtonSalt(
    labelRes: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    style: com.lonx.lyrico.ui.components.button.PillButtonStyle,
    colors: com.lonx.lyrico.ui.components.button.PillButtonColors,
    iconSize: androidx.compose.ui.unit.Dp,
    iconOnly: Boolean = false
) {
    PillButton(
        text = stringResource(labelRes), onClick = onClick, showText = !iconOnly,
        style = style, colors = colors,
        leading = {
            Icon(
                painter = androidx.compose.ui.graphics.vector.rememberVectorPainter(icon),
                contentDescription = if (iconOnly) stringResource(labelRes) else null,
                modifier = Modifier.size(iconSize), tint = colors.contentColor(false, true)
            )
        }
    )
}
