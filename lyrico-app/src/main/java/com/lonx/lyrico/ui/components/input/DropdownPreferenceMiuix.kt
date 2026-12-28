package com.lonx.lyrico.ui.components.input

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import com.lonx.lyrico.ui.components.effect.LocalMiuixMenuWindowHost
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.DropdownArrowEndAction
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.glassPopupAnchorValue
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Standard preference row and native popup share the app's interface material. */
@Composable
internal fun MiuixDropdownPreference(
    title: String,
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    showValue: Boolean = true,
    renderInRootScaffold: Boolean = true,
    useWindowHost: Boolean = LocalMiuixMenuWindowHost.current,
    valueText: String? = null,
    startAction: (@Composable () -> Unit)? = null,
) {
    val backdrop = LocalMiuixBackdrop.current
    if (backdrop != null && valueText == null) {
        GlassDropdownPreference(
            title = title,
            items = items,
            selectedIndex = selectedIndex,
            onSelectedIndexChange = onSelectedIndexChange,
            modifier = modifier,
            summary = summary,
            enabled = enabled,
            showValue = showValue,
            startAction = startAction,
            renderInRootScaffold = renderInRootScaffold && !useWindowHost,
            backdrop = backdrop,
        )
        return
    }
    val haptic = LocalHapticFeedback.current
    MiuixDropdownPreference(
        title = title,
        entry = DropdownEntry(items.mapIndexed { index, item ->
            DropdownItem(
                text = item,
                selected = index == selectedIndex,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    onSelectedIndexChange(index)
                },
            )
        }),
        modifier = modifier,
        summary = summary,
        enabled = enabled,
        showValue = showValue,
        valueText = valueText,
        renderInRootScaffold = renderInRootScaffold,
        useWindowHost = useWindowHost,
        startAction = startAction,
    )
}

/** Structured options retain their descriptions, selected state and callbacks. */
@Composable
internal fun MiuixDropdownPreference(
    title: String,
    entry: DropdownEntry,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    showValue: Boolean = true,
    renderInRootScaffold: Boolean = true,
    useWindowHost: Boolean = LocalMiuixMenuWindowHost.current,
    collapseOnSelection: Boolean = true,
    valueText: String? = null,
    startAction: (@Composable () -> Unit)? = null,
) {
    val backdrop = LocalMiuixBackdrop.current
    var expanded by remember(backdrop, useWindowHost) { mutableStateOf(false) }
    var holdDown by remember(backdrop, useWindowHost) { mutableStateOf(false) }
    val actualEnabled = enabled && entry.enabled && entry.items.isNotEmpty()
    LaunchedEffect(actualEnabled) {
        if (!actualEnabled) expanded = false
    }
    val haptic = LocalHapticFeedback.current
    val actionColor = if (actualEnabled) MiuixTheme.colorScheme.onSurfaceVariantActions
        else MiuixTheme.colorScheme.disabledOnSecondaryVariant
    BasicComponent(
        modifier = modifier,
        title = title,
        summary = summary,
        startAction = startAction,
        endActions = {
            val anchor = if (backdrop != null) rememberGlassPopupAnchor() else null
            val value = valueText ?: entry.items.firstOrNull { it.selected }?.text
            Row(
                modifier = if (anchor != null) Modifier.glassPopupAnchorValue(anchor) else Modifier,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showValue && !value.isNullOrEmpty()) {
                    Text(
                        text = value,
                        modifier = Modifier.padding(end = 8.dp).weight(1f, fill = false),
                        fontSize = MiuixTheme.textStyles.body2.fontSize,
                        color = actionColor,
                        textAlign = TextAlign.End,
                    )
                }
                DropdownArrowEndAction(actionColor = actionColor)
            }
            MiuixListPopup(
                show = expanded && actualEnabled,
                items = entry.items,
                onDismissRequest = { expanded = false },
                onDismissFinished = { holdDown = false },
                renderInRootScaffold = renderInRootScaffold,
                useWindowHost = useWindowHost,
                collapseOnSelection = collapseOnSelection,
                valueAnchor = anchor,
            )
        },
        enabled = actualEnabled,
        holdDownState = holdDown,
        role = Role.DropdownList,
        onClick = {
            expanded = !expanded
            if (expanded) {
                holdDown = true
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
            }
        },
    )
}
