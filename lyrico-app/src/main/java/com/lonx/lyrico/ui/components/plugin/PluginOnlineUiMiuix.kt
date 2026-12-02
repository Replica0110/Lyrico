package com.lonx.lyrico.ui.components.plugin

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.input.MiuixMenuButton
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.preference.RadioButtonPreference

@Composable
internal fun PluginImportMenuMiuix(
    enabled: Boolean,
    onLocal: () -> Unit,
    onOnline: () -> Unit,
    onCheckUpdates: () -> Unit,
) {
    val local = stringResource(R.string.plugin_import_local)
    val online = stringResource(R.string.plugin_import_online)
    val check = stringResource(R.string.plugin_check_updates)
    val label = stringResource(R.string.plugin_import_archive)
    MiuixMenuButton(
        entry = DropdownEntry(
            items = listOf(
                DropdownItem(text = local, onClick = onLocal),
                DropdownItem(text = online, onClick = onOnline),
                DropdownItem(text = check, onClick = onCheckUpdates),
            ),
        ),
        enabled = enabled,
    ) {
        Icon(LucideIcons.Plus, label, modifier = androidx.compose.ui.Modifier.size(24.dp))
    }
}

@Composable
internal fun PluginUpdateSourceListMiuix(entries: List<PluginUpdateSourceEntry>) {
    Card {
        entries.forEach { entry ->
            RadioButtonPreference(
                title = entry.title,
                summary = entry.summary,
                selected = entry.selected,
                onClick = entry.onSelect,
            )
        }
    }
}
