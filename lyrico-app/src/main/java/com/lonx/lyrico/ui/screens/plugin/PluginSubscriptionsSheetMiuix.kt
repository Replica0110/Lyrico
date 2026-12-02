package com.lonx.lyrico.ui.screens.plugin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.entity.PluginSubscriptionEntity
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.input.MiuixMenuButton
import com.lonx.lyrico.ui.theme.isDarkTheme
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun PluginSubscriptionItemMiuix(
    source: PluginSubscriptionEntity, status: String, actions: SubscriptionActions, onOpen: () -> Unit
) {
    val entry = DropdownEntry(items = actions.items.map { DropdownItem(text = it.text, summary = it.summary, onClick = it.onClick) })
    Card(
        Modifier.fillMaxWidth().then(if (!source.enabled) Modifier.alpha(0.6f) else Modifier),
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer)
    ) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(source.name, style = MiuixTheme.textStyles.body1, fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(source.url, style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(status, style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            MiuixMenuButton(entry = entry) { Icon(LucideIcons.EllipsisVertical, stringResource(R.string.cd_more_actions)) }
        }
    }
}

@Composable
internal fun SubscriptionDetailHeaderMiuix(source: PluginSubscriptionEntity, status: String) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(source.url, style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            Text(status, style = MiuixTheme.textStyles.body1, fontWeight = FontWeight.Medium, color = MiuixTheme.colorScheme.onSurface)
        }
    }
}

@Composable
internal fun PluginCatalogActionColorsMiuix(): com.lonx.lyrico.ui.components.button.PillButtonColors =
    com.lonx.lyrico.ui.components.button.PillButtonDefaults.colors(
        contentColor = MiuixTheme.colorScheme.onSurface.copy(alpha = if (isDarkTheme) 0.7f else 0.9f),
        containerColor = MiuixTheme.colorScheme.surface
    )

@Composable
internal fun PluginCatalogActionIconMiuix(
    icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, tint: androidx.compose.ui.graphics.Color
) {
    Icon(imageVector = icon, contentDescription = null, modifier = modifier.size(16.dp), tint = tint)
}

@Composable
internal fun SubscriptionEditorFieldsMiuix(name: TextFieldState, url: TextFieldState, saving: Boolean, focus: FocusRequester) {
    TextField(
        state = name,
        label = stringResource(R.string.plugin_subscription_name),
        useLabelAsPlaceholder = true,
        readOnly = saving,
        lineLimits = TextFieldLineLimits.SingleLine,
        modifier = Modifier.fillMaxWidth()
    )
    TextField(
        state = url,
        label = stringResource(R.string.plugin_online_url),
        useLabelAsPlaceholder = true,
        readOnly = saving,
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        modifier = Modifier.fillMaxWidth().focusRequester(focus)
    )
}
