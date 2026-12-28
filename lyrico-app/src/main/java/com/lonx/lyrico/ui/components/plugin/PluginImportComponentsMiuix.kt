package com.lonx.lyrico.ui.components.plugin

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.plugin.install.PluginInstallFailed
import com.lonx.lyrico.plugin.install.PluginVersionConflict
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import com.lonx.lyrico.ui.components.effect.MiuixPanelBackdrop
import com.lonx.lyrico.ui.components.sheet.MiuixSheetCard
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

@Composable
internal fun PluginImportEntryMiuix(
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
        MiuixTheme.colorScheme.error
    } else conflict?.toImportConflictColorMiuix()
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth().then(if (selected == null) Modifier else Modifier.toggleable(
                value = selected, enabled = enabled, role = Role.Checkbox, onValueChange = onCheckedChange)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selected != null) {
                        Checkbox(
                            state = if (selected) ToggleableState.On else ToggleableState.Off,
                            enabled = enabled, onClick = { onCheckedChange(!selected) })
                        Spacer(Modifier.width(12.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(2.dp))
                        PluginEntrySubTextMiuix(id)
                    }
                }
                Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (status != null && statusColor != null) ImportStatusBadgeMiuix(status, statusColor)
                    PluginEntrySubTextMiuix(stringResource(R.string.plugin_import_version, version))
                    details.forEach { PluginEntrySubTextMiuix(it) }
                    supportingContent?.invoke()
                }
            }
            trailingContent?.let {
                Box(Modifier.padding(end = 16.dp), contentAlignment = Alignment.Center) { it() }
            }
        }
    }
    MiuixSheetCard { content() }
}

@Composable
private fun PluginEntrySubTextMiuix(text: String) {
    Text(text, fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
}

@Composable
private fun PluginVersionConflict.toImportConflictColorMiuix(): Color = when (this) {
    PluginVersionConflict.NONE, PluginVersionConflict.UPDATE -> MiuixTheme.colorScheme.primary
    PluginVersionConflict.OVERWRITE -> MiuixTheme.colorScheme.onTertiaryContainer
    PluginVersionConflict.DOWNGRADE -> MiuixTheme.colorScheme.error
}

@Composable
internal fun PluginImportSectionTitleMiuix(text: String) {
    SmallTitle(text = text, insideMargin = PaddingValues(horizontal = 4.dp, vertical = 8.dp))
}

@Composable
internal fun ImportStatusBadgeMiuix(text: String, color: Color) {
    Text(text, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(color.copy(alpha = 0.14f))
            .padding(horizontal = 6.dp, vertical = 2.dp))
}

@Composable
private fun PluginErrorCard(content: @Composable ColumnScope.() -> Unit) {
    // 保留错误提示的背景和文字对比度，避免与面板内普通选项混淆。
    val colors = CardDefaults.defaultColors(color = colorScheme.errorContainer, contentColor = colorScheme.onErrorContainer)
    if (LocalMiuixBackdrop.current is MiuixPanelBackdrop) {
        GlassCard(colors = colors, content = content)
    } else {
        Card(colors = colors, content = content)
    }
}

@Composable
internal fun PluginSheetErrorMiuix(message: String) {
    PluginErrorCard {
        Text(message, modifier = Modifier.padding(12.dp), color = MiuixTheme.colorScheme.onErrorContainer,
            fontSize = MiuixTheme.textStyles.body2.fontSize)
    }
}

@Composable
internal fun PluginImportFailedItemMiuix(
    failed: PluginInstallFailed,
    title: String,
    subtitle: String,
    versionChange: String,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
) {

    PluginErrorCard {
        BasicComponent(
            onClick = {
                onToggleExpanded()
            },
            modifier = Modifier.animateContentSize()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onErrorContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                failed.conflict?.let { conflict ->
                    ImportStatusBadgeMiuix(
                        text = conflict.toImportConflictText(),
                        color = colorScheme.error
                    )
                }

                Text(
                    text = if (expanded) {
                        stringResource(R.string.plugin_import_collapse)
                    } else {
                        stringResource(R.string.plugin_import_expand)
                    },
                    fontSize = 12.sp,
                    color = colorScheme.onErrorContainer,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }

            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = colorScheme.onErrorContainer.copy(alpha = 0.82f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (versionChange.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = versionChange,
                    fontSize = 12.sp,
                    color = colorScheme.onErrorContainer.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = failed.reason,
                fontSize = 12.sp,
                color = colorScheme.onErrorContainer,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = if (expanded) TextOverflow.Clip else TextOverflow.Ellipsis
            )
        }
    }
}
