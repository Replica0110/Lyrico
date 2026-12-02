@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.plugin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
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
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.input.SaltTextInput
import com.moriafly.salt.ui.Icon
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.popup.PopupMenu
import com.moriafly.salt.ui.popup.PopupMenuItem
import com.moriafly.salt.ui.popup.rememberPopupState

@Composable
internal fun PluginSubscriptionItemSalt(
    source: PluginSubscriptionEntity, status: String, actions: SubscriptionActions, onOpen: () -> Unit
) {
    val popup = rememberPopupState()
    RoundedColumn(Modifier.fillMaxWidth().then(if (!source.enabled) Modifier.alpha(0.6f) else Modifier)) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(source.name, style = SaltTheme.textStyles.main.copy(fontWeight = FontWeight.SemiBold),
                    color = SaltTheme.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(source.url, style = SaltTheme.textStyles.sub, color = SaltTheme.colors.subText,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(status, style = SaltTheme.textStyles.sub, color = SaltTheme.colors.subText,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(contentAlignment = Alignment.Center) {
                SaltIconButton(LucideIcons.EllipsisVertical, stringResource(R.string.cd_more_actions), onClick = popup::expend)
                PopupMenu(expanded = popup.expend, onDismissRequest = popup::dismiss) {
                    actions.items.forEach { item ->
                        PopupMenuItem(
                            text = item.text, sub = item.summary,
                            onClick = { popup.dismiss(); item.onClick?.invoke() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SubscriptionDetailHeaderSalt(source: PluginSubscriptionEntity, status: String) {
    RoundedColumn(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(source.url, style = SaltTheme.textStyles.sub, color = SaltTheme.colors.subText)
            Text(status, style = SaltTheme.textStyles.main.copy(fontWeight = FontWeight.Medium), color = SaltTheme.colors.text)
        }
    }
}

@Composable
internal fun PluginCatalogActionColorsSalt(): com.lonx.lyrico.ui.components.button.PillButtonColors =
    com.lonx.lyrico.ui.components.button.PillButtonDefaults.colors(
        contentColor = SaltTheme.colors.text,
        containerColor = SaltTheme.colors.text.copy(alpha = 0.08f)
    )

@Composable
internal fun PluginCatalogActionIconSalt(
    icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, tint: androidx.compose.ui.graphics.Color
) {
    Icon(
        painter = androidx.compose.ui.graphics.vector.rememberVectorPainter(icon),
        contentDescription = null, modifier = modifier, tint = tint
    )
}

@Composable
internal fun SubscriptionEditorFieldsSalt(name: TextFieldState, url: TextFieldState, saving: Boolean, focus: FocusRequester) {
    RoundedColumn(paddingValues = PaddingValues(0.dp)) {
        SaltTextInput(
            state = name,
            hint = stringResource(R.string.plugin_subscription_name),
            readOnly = saving
        )
    }
    RoundedColumn(paddingValues = PaddingValues(0.dp)) {
        SaltTextInput(
            state = url,
            hint = stringResource(R.string.plugin_online_url),
            readOnly = saving,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.focusRequester(focus)
        )
    }
}
