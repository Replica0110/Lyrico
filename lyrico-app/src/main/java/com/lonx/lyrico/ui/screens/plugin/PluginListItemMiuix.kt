@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.lonx.lyrico.ui.screens.plugin

import androidx.compose.animation.animateContentSize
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
import com.lonx.lyrico.plugin.distribution.PluginUpdateState
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.button.PillButtonSize
import com.lonx.lyrico.ui.components.button.inlineIconOnGlass
import com.lonx.lyrico.ui.components.card.MiuixListCard
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.plugin.PluginIcon
import com.lonx.lyrico.ui.components.plugin.labelRes
import com.lonx.lyrico.ui.theme.isDarkTheme
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme


@Composable
internal fun PluginListItemMiuix(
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
        CompactPluginListItemMiuix(
            update, onUpdate, onCancelUpdate, plugin, enabled, onUninstall,
            onRename, onCheckChanged, onConfig, modifier
        )
        return
    }
    val actionStyle = PillButtonDefaults.style(PillButtonSize.Medium).copy(
        height = 35.dp,
        contentPadding = PaddingValues(horizontal = 10.dp),
        shape = CircleShape,
        textStyle = MiuixTheme.textStyles.body2.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium)
    )
    val actionColors = PillButtonDefaults.colors(
        contentColor = colorScheme.onSurface.copy(alpha = if (isDarkTheme) 0.7f else 0.9f),
        containerColor = colorScheme.secondaryContainer.copy(alpha = 0.8f)
    )
    val dangerColors = PillButtonDefaults.colors(
        contentColor = colorScheme.error,
        containerColor = colorScheme.errorContainer.copy(alpha = 0.45f)
    )
    val pluginName = plugin.displayName
    val pluginTypeText = plugin.displaySourceTypes.map { stringResource(it.labelRes()) }.joinToString(" / ")
    val hasDescription = plugin.description.isNotBlank()
    var expanded by rememberSaveable(plugin.id) { mutableStateOf(false) }
    MiuixListCard(
        modifier = modifier,
        insideMargin = PaddingValues(16.dp),
        onClick = { if (hasDescription) expanded = !expanded }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PluginIcon(plugin.iconPath, pluginName, size = 40.dp)
            Column(Modifier.weight(1f).padding(end = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(pluginName, fontSize = 17.sp, fontWeight = FontWeight(550), color = colorScheme.onSurface,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                }
                Text(pluginTypeText, fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.plugin_version_with_value, plugin.versionName), fontSize = 12.sp,
                    modifier = Modifier.padding(top = 2.dp), fontWeight = FontWeight(550),
                    color = colorScheme.onSurfaceVariantSummary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.plugin_api_versions_with_value, plugin.apiVersion, plugin.minHostApiVersion),
                    fontSize = 12.sp, fontWeight = FontWeight(550), color = colorScheme.onSurfaceVariantSummary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.plugin_author_with_value, plugin.author), fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 1.dp), fontWeight = FontWeight(550),
                    color = colorScheme.onSurfaceVariantSummary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Switch(checked = enabled, onCheckedChange = { if (it != enabled) onCheckChanged(it) })
        }
        if (hasDescription) {
            Box(Modifier.padding(top = 4.dp).animateContentSize(
                animationSpec = androidx.compose.animation.core.tween(250, easing = androidx.compose.animation.core.FastOutSlowInEasing)
            )) {
                Text(plugin.description, fontSize = 14.sp, color = colorScheme.onSurfaceVariantSummary,
                    overflow = if (expanded) TextOverflow.Clip else TextOverflow.Ellipsis,
                    maxLines = if (expanded) Int.MAX_VALUE else 3)
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 8.dp), thickness = 0.5.dp, color = colorScheme.outline.copy(alpha = 0.5f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PluginActionButtonMiuix(R.string.plugin_config, LucideIcons.Settings, onConfig, actionStyle, actionColors, 20.dp)
                PluginActionButtonMiuix(R.string.plugin_custom_name, LucideIcons.Pencil, onRename, actionStyle, actionColors, 20.dp)
                if (update != null) PillButton(
                    text = pluginUpdateActionText(update),
                    onClick = if (update.isDownloading) onCancelUpdate else onUpdate,
                    enabled = !update.isInstalling, style = actionStyle, colors = actionColors,
                    leading = {
                        Icon(if (update.isDownloading) LucideIcons.Close else LucideIcons.Download, null,
                            Modifier.size(20.dp), tint = actionColors.contentColor(false, !update.isInstalling))
                    }
                )
            }
            PluginActionButtonMiuix(R.string.plugin_uninstall, LucideIcons.Trash, onUninstall, actionStyle, dangerColors, 20.dp)
        }
    }
}

@Composable
private fun CompactPluginListItemMiuix(
    update: PluginUpdateState?, onUpdate: () -> Unit, onCancelUpdate: () -> Unit,
    plugin: SourcePluginEntity, enabled: Boolean, onUninstall: () -> Unit, onRename: () -> Unit,
    onCheckChanged: (Boolean) -> Unit, onConfig: () -> Unit, modifier: Modifier = Modifier
) {
    val pluginName = plugin.displayName
    val versionText = if (update?.isDownloading == true) "${plugin.versionName}  ${update.percent}%" else plugin.versionName
    val pluginTypeText = plugin.displaySourceTypes.map { stringResource(it.labelRes()) }.joinToString(" / ")
    val actionStyle = PillButtonDefaults.style(PillButtonSize.Small).copy(
        height = 30.dp, iconOnlyPadding = PaddingValues(6.dp), shape = CircleShape
    )
    val actionColors = PillButtonDefaults.colors(
        contentColor = colorScheme.onSurface.copy(alpha = if (isDarkTheme) 0.7f else 0.9f),
        containerColor = colorScheme.secondaryContainer.copy(alpha = 0.8f)
    ).inlineIconOnGlass()
    val dangerColors = PillButtonDefaults.colors(
        contentColor = colorScheme.error, containerColor = colorScheme.errorContainer.copy(alpha = 0.45f),
    ).inlineIconOnGlass()
    MiuixListCard(modifier = modifier, insideMargin = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            PluginIcon(plugin.iconPath, pluginName, size = 36.dp)
            Column(Modifier.weight(1f)) {
                Text(pluginName, fontSize = 16.sp, fontWeight = FontWeight(550), color = colorScheme.onSurface,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(pluginTypeText, fontSize = 11.sp, color = colorScheme.onSurfaceVariantSummary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.plugin_version_with_value, versionText), fontSize = 11.sp,
                    color = colorScheme.onSurfaceVariantSummary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.plugin_api_versions_with_value, plugin.apiVersion, plugin.minHostApiVersion),
                    fontSize = 11.sp, color = colorScheme.onSurfaceVariantSummary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Switch(checked = enabled, onCheckedChange = { if (it != enabled) onCheckChanged(it) })
        }
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            if (update != null) PillButton(
                text = pluginUpdateActionText(update), onClick = if (update.isDownloading) onCancelUpdate else onUpdate,
                enabled = !update.isInstalling, showText = false, style = actionStyle, colors = actionColors,
                leading = {
                    Icon(if (update.isDownloading) LucideIcons.Close else LucideIcons.Download,
                        pluginUpdateActionText(update), Modifier.size(18.dp),
                        tint = actionColors.contentColor(false, !update.isInstalling))
                }
            )
            PluginActionButtonMiuix(R.string.plugin_config, LucideIcons.Settings, onConfig, actionStyle, actionColors, 18.dp, true)
            PluginActionButtonMiuix(R.string.plugin_custom_name, LucideIcons.Pencil, onRename, actionStyle, actionColors, 18.dp, true)
            PluginActionButtonMiuix(R.string.plugin_uninstall, LucideIcons.Trash, onUninstall, actionStyle, dangerColors, 18.dp, true)
        }
    }
}

@Composable
private fun PluginActionButtonMiuix(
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
            Icon(icon, if (iconOnly) stringResource(labelRes) else null, Modifier.size(iconSize),
                tint = colors.contentColor(false, true))
        }
    )
}
