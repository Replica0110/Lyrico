@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.plugin

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.dialog.SaltConfirmDialog
import com.lonx.lyrico.ui.components.dialog.SaltInputDialog
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.components.tabs.AppTabs
import com.moriafly.salt.ui.CardDefaults as SaltCardDefaults
import com.moriafly.salt.ui.ItemOuterTitle
import com.moriafly.salt.ui.ItemTip

@Composable
internal fun PluginManagerTypeTabsSalt(
    tabs: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    content: @Composable () -> Unit
) {
    Column {
        AppTabs(tabs = tabs, selectedIndex = selectedIndex, onSelected = onSelected)
        ItemTip(text = stringResource(R.string.search_source_priority_tip))
        content()
    }
}

@Composable
internal fun PluginManagerImportSectionTitleSalt(text: String, error: Boolean = false) {
    ItemOuterTitle(text = text)
}

@Composable
internal fun PluginManagerUninstallDialogSalt(
    show: Boolean,
    message: String?,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    if (show) {
        SaltConfirmDialog(
            title = stringResource(R.string.plugin_uninstall),
            summary = message.orEmpty(),
            onDismissRequest = onDismiss,
            onConfirm = onConfirm,
            cancelText = stringResource(R.string.cancel),
            confirmText = stringResource(R.string.confirm),
        )
    }
}

@Composable
internal fun PluginManagerCompactActionSalt(compactMode: Boolean, onClick: () -> Unit) {
    SaltIconButton(
        icon = if (compactMode) LucideIcons.LayoutGrid else LucideIcons.List,
        label = stringResource(
            if (compactMode) R.string.plugin_switch_to_detailed
            else R.string.plugin_switch_to_compact
        ),
        onClick = onClick
    )
}

@Composable
internal fun pluginManagerVisualsSalt(): PluginManagerVisuals = PluginManagerVisuals(
    contentPadding = { scaffoldContentPadding(it) },
    listModifier = Modifier,
    overscroll = rememberOverscrollEffect(),
    itemShape = SaltCardDefaults.shape,
)

@Composable
internal fun PluginManagerRenameDialogSalt(show: Boolean, state: TextFieldState, hint: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    if (show) SaltInputDialog(title = stringResource(R.string.plugin_custom_name), state = state, hint = hint,
        onDismissRequest = onDismiss, onConfirm = onConfirm,
        cancelText = stringResource(R.string.cancel), confirmText = stringResource(R.string.confirm))
}
