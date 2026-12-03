package com.lonx.lyrico.ui.screens.plugin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton as IconButton
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import com.lonx.lyrico.ui.components.dialog.MiuixDialog
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.dialog.dialogInputFocusModifier
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.plugin.PluginImportMenu
import com.lonx.lyrico.ui.components.scaffold.pageOverscrollMiuix
import com.lonx.lyrico.ui.components.scaffold.scaffoldTopHorizontalPadding
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
internal fun PluginManagerTypeTabsMiuix(
    tabs: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    content: @Composable () -> Unit
) {
    Column {
        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 8.dp)) {
            TabRowWithContour(tabs = tabs, selectedTabIndex = selectedIndex, onTabSelected = onSelected)
        }
        Text(
            text = stringResource(R.string.search_source_priority_tip),
            fontSize = MiuixTheme.textStyles.footnote1.fontSize,
            color = colorScheme.onSurfaceVariantActions,
            modifier = Modifier.padding(12.dp)
        )
        content()
    }
}

@Composable
internal fun PluginManagerImportSectionTitleMiuix(text: String, error: Boolean = false) {
    SmallTitle(text = text, insideMargin = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
        textColor = if (error) colorScheme.error else colorScheme.onSurfaceVariantActions)
}

@Composable
internal fun PluginManagerUninstallDialogMiuix(
    show: Boolean,
    message: String?,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onConfirm: () -> Unit
) {
    YesNoDialog(
        show = show,
        title = stringResource(R.string.plugin_uninstall),
        summary = message,
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
        onConfirm = onConfirm
    )
}

@Composable
internal fun PluginManagerTopBarMiuix(compactMode: Boolean, isBusy: Boolean, toggleCompactMode: () -> Unit,
    onBack: () -> Unit, onLocal: () -> Unit, onOnline: () -> Unit, onCheckUpdates: () -> Unit, scrollBehavior: PageScrollBehavior) {
    MiuixTopAppBar(
        title = stringResource(id = R.string.plugin_manager_title),
        navigationIcon = {
            IconButton(onClick = { onBack() }) {
                Icon(
                    imageVector = LucideIcons.ArrowLeft,
                    contentDescription = stringResource(R.string.action_back)
                )
            }
        },
        actions = {
            IconButton(
                onClick = toggleCompactMode
            ) {
                Icon(
                    imageVector = if (compactMode) {
                        LucideIcons.LayoutGrid
                    } else {
                        LucideIcons.List
                    },
                    contentDescription = stringResource(
                        if (compactMode) {
                            R.string.plugin_switch_to_detailed
                        } else {
                            R.string.plugin_switch_to_compact
                        }
                    )
                )
            }

            PluginImportMenu(
                enabled = !isBusy,
                onLocal = { onLocal() },
                onOnline = { onOnline() },
                onCheckUpdates = onCheckUpdates
            )
        },
        scrollBehavior = scrollBehavior
    )
}

@Composable
internal fun pluginManagerVisualsMiuix(behavior: PageScrollBehavior): PluginManagerVisuals = PluginManagerVisuals(
    contentPadding = { scaffoldTopHorizontalPadding(it) },
    listModifier = Modifier.scrollEndHaptic().pageOverscrollMiuix(behavior).nestedScroll(behavior.nestedScrollConnection),
    overscroll = null,
    itemShape = RoundedCornerShape(CardDefaults.CornerRadius),
)

@Composable
internal fun PluginManagerRenameDialogMiuix(show: Boolean, state: TextFieldState, hint: String,
    onDismiss: () -> Unit, onDismissFinished: () -> Unit, onConfirm: () -> Unit) {
    MiuixDialog(title = stringResource(R.string.plugin_custom_name), show = show,
        onDismissRequest = onDismiss, onDismissFinished = onDismissFinished) {
        val inputModifier = dialogInputFocusModifier(state, show)
        Column {
            TextField(modifier = Modifier.fillMaxWidth().then(inputModifier), state = state, label = hint,
                useLabelAsPlaceholder = true, lineLimits = TextFieldLineLimits.SingleLine)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(text = stringResource(R.string.cancel), onClick = onDismiss, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(20.dp))
                TextButton(text = stringResource(R.string.confirm), onClick = onConfirm,
                    modifier = Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
            }
        }
    }
}
