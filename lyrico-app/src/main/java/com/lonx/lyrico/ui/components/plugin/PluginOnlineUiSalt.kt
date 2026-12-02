@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.plugin

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.moriafly.salt.ui.ItemCheck
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.popup.PopupMenu
import com.moriafly.salt.ui.popup.PopupMenuItem
import com.moriafly.salt.ui.popup.rememberPopupState

@Composable
internal fun PluginImportMenuSalt(
    enabled: Boolean,
    onLocal: () -> Unit,
    onOnline: () -> Unit,
    onCheckUpdates: () -> Unit,
) {
    val local = stringResource(R.string.plugin_import_local)
    val online = stringResource(R.string.plugin_import_online)
    val check = stringResource(R.string.plugin_check_updates)
    val label = stringResource(R.string.plugin_import_archive)
    val popup = rememberPopupState()
    Box {
        SaltIconButton(LucideIcons.Plus, label, enabled = enabled, onClick = popup::expend)
        PopupMenu(expanded = popup.expend, onDismissRequest = popup::dismiss) {
            PopupMenuItem(text = local, onClick = { popup.dismiss(); onLocal() })
            PopupMenuItem(text = online, onClick = { popup.dismiss(); onOnline() })
            PopupMenuItem(text = check, onClick = { popup.dismiss(); onCheckUpdates() })
        }
    }
}

@Composable
internal fun PluginUpdateSourceListSalt(entries: List<PluginUpdateSourceEntry>) {
    RoundedColumn {
        entries.forEach { entry ->
            ItemCheck(
                text = entry.title,
                sub = entry.summary,
                state = entry.selected,
                onChange = { checked -> if (checked) entry.onSelect() },
            )
        }
    }
}
