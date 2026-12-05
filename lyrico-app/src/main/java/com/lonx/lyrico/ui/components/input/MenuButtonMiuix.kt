package com.lonx.lyrico.ui.components.input

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import com.lonx.lyrico.ui.components.effect.LocalMiuixMenuWindowHost
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.IconButtonDefaults
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton as IconButton

/** Native icon-button trigger and grouped native popup rows. */
@Composable
internal fun MiuixMenuButton(
    entries: List<DropdownEntry>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minWidth: Dp = IconButtonDefaults.MinWidth,
    minHeight: Dp = IconButtonDefaults.MinHeight,
    collapseOnSelection: Boolean = entries.size <= 1,
    useWindowHost: Boolean = LocalMiuixMenuWindowHost.current,
    content: @Composable () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var holdDown by remember { mutableStateOf(false) }
    val actualEnabled = enabled && entries.any { it.enabled && it.items.isNotEmpty() }
    LaunchedEffect(actualEnabled) { if (!actualEnabled) expanded = false }
    val haptic = LocalHapticFeedback.current
    Box(modifier) {
        IconButton(
            onClick = {
                expanded = !expanded
                if (expanded) {
                    holdDown = true
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                }
            },
            enabled = actualEnabled,
            holdDownState = holdDown,
            minWidth = minWidth,
            minHeight = minHeight,
            content = content,
        )
        MiuixListPopup(
            show = expanded && actualEnabled,
            entries = entries,
            onDismissRequest = { expanded = false },
            onDismissFinished = { holdDown = false },
            collapseOnSelection = collapseOnSelection,
            useWindowHost = useWindowHost,
        )
    }
}

@Composable
internal fun MiuixMenuButton(
    entry: DropdownEntry,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minWidth: Dp = IconButtonDefaults.MinWidth,
    minHeight: Dp = IconButtonDefaults.MinHeight,
    collapseOnSelection: Boolean = true,
    useWindowHost: Boolean = LocalMiuixMenuWindowHost.current,
    content: @Composable () -> Unit,
) {
    MiuixMenuButton(
        entries = listOf(entry),
        modifier = modifier,
        enabled = enabled,
        minWidth = minWidth,
        minHeight = minHeight,
        collapseOnSelection = collapseOnSelection,
        useWindowHost = useWindowHost,
        content = content,
    )
}
