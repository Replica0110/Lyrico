@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.plugin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.plugin.install.PluginInstallFailed
import com.lonx.lyrico.plugin.install.PluginVersionConflict
import com.moriafly.salt.ui.Icon
import com.moriafly.salt.ui.Item
import com.moriafly.salt.ui.ItemArrowType
import com.moriafly.salt.ui.ItemOuterTitle
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.icons.Check
import com.moriafly.salt.ui.icons.SaltIcons
import com.moriafly.salt.ui.icons.Uncheck
import com.moriafly.salt.ui.innerPadding

@Composable
internal fun PluginImportEntrySalt(
    name: String,
    id: String,
    version: String,
    details: List<String>,
    conflict: PluginVersionConflict? = null,
    selected: Boolean? = null,
    enabled: Boolean = true,
    compatible: Boolean = true,
    supportingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    onCheckedChange: (Boolean) -> Unit = {},
    status: String?,
) {
    val statusColor = if (!compatible) {
        SaltTheme.colors.error
    } else conflict?.toImportConflictColorSalt()
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth().then(if (selected == null) Modifier else Modifier.toggleable(
                value = selected, enabled = enabled, role = Role.Checkbox, onValueChange = onCheckedChange)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = SaltTheme.dimens.item).innerPadding(vertical = false),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selected != null) {
                        Icon(
                            painter = rememberVectorPainter(if (selected) SaltIcons.Check else SaltIcons.Uncheck),
                            contentDescription = null, modifier = Modifier.size(SaltTheme.dimens.itemIcon),
                            tint = if (enabled) SaltTheme.colors.highlight else SaltTheme.colors.subText)
                        Spacer(Modifier.width(SaltTheme.dimens.subPadding))
                    }
                    Column(Modifier.weight(1f).then(Modifier.innerPadding(horizontal = false))) {
                        Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(2.dp))
                        PluginEntrySubTextSalt(id)
                    }
                }
                Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (status != null && statusColor != null) ImportStatusBadgeSalt(status, statusColor)
                    PluginEntrySubTextSalt(stringResource(R.string.plugin_import_version, version))
                    details.forEach { PluginEntrySubTextSalt(it) }
                    supportingContent?.invoke()
                }
            }
            trailingContent?.let {
                Box(Modifier.padding(end = 16.dp), contentAlignment = Alignment.Center) { it() }
            }
        }
    }
    RoundedColumn { content() }
}

@Composable
private fun PluginEntrySubTextSalt(text: String) {
    Text(text,
        style = SaltTheme.textStyles.sub, color = SaltTheme.colors.subText)
}

@Composable
private fun PluginVersionConflict.toImportConflictColorSalt(): Color = when (this) {
    PluginVersionConflict.NONE, PluginVersionConflict.UPDATE -> SaltTheme.colors.highlight
    PluginVersionConflict.OVERWRITE -> SaltTheme.colors.subText
    PluginVersionConflict.DOWNGRADE -> SaltTheme.colors.error
}

@Composable
internal fun PluginImportSectionTitleSalt(text: String) {
    ItemOuterTitle(text = text)
}

@Composable
internal fun ImportStatusBadgeSalt(text: String, color: Color) {
    Text(text,
        style = SaltTheme.textStyles.sub.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
        color = color, maxLines = 1, modifier = Modifier.clip(SaltTheme.shapes.small)
            .background(color.copy(alpha = 0.14f)).padding(horizontal = 6.dp, vertical = 2.dp))
}

@Composable
internal fun PluginSheetErrorSalt(message: String) {
    RoundedColumn {
        Text(message, modifier = Modifier.padding(12.dp),
            color = SaltTheme.colors.error, style = SaltTheme.textStyles.sub)
    }
}

@Composable
internal fun PluginImportFailedItemSalt(
    failed: PluginInstallFailed,
    title: String,
    subtitle: String,
    versionChange: String,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
) {
    RoundedColumn {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            Item(
                onClick = { onToggleExpanded() },
                text = title,
                sub = subtitle.ifBlank { null },
                textColor = SaltTheme.colors.error,
                subColor = SaltTheme.colors.error.copy(alpha = 0.82f),
                tag = if (expanded) stringResource(R.string.plugin_import_collapse)
                else stringResource(R.string.plugin_import_expand),
                arrowType = ItemArrowType.None,
            )
            if (versionChange.isNotBlank()) Text(
                text = versionChange,
                style = SaltTheme.textStyles.sub,
                color = SaltTheme.colors.error.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.innerPadding(vertical = false)
            )
            Text(
                text = failed.reason,
                style = SaltTheme.textStyles.sub,
                color = SaltTheme.colors.error,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = if (expanded) TextOverflow.Clip else TextOverflow.Ellipsis,
                modifier = Modifier.innerPadding(vertical = false)
            )
        }
    }
}
