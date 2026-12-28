package com.lonx.lyrico.ui.components.input

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.isSpecified
import com.lonx.lyrico.ui.components.bar.LocalTopBarButtonSize
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.button.MiuixGlassIconButton
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import com.lonx.lyrico.ui.components.effect.LocalMiuixMenuWindowHost
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.IconButtonDefaults
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassIconDropdownMenu
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor

/** 行内按钮不绘制底色。标准顶栏继承顶栏样式，自定义页头可指定按钮背景，弹出的菜单跟随窗口。 */
@Composable
internal fun MiuixMenuButton(
    entries: List<DropdownEntry>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minWidth: Dp = IconButtonDefaults.MinWidth,
    minHeight: Dp = IconButtonDefaults.MinHeight,
    collapseOnSelection: Boolean = entries.size <= 1,
    useWindowHost: Boolean = LocalMiuixMenuWindowHost.current,
    buttonBackdrop: Backdrop? = null,
    content: @Composable () -> Unit,
) {
    val backdrop = LocalMiuixBackdrop.current
    var expanded by remember(backdrop, useWindowHost) { mutableStateOf(false) }
    var holdDown by remember(backdrop, useWindowHost) { mutableStateOf(false) }
    val actualEnabled = enabled && entries.any { it.enabled && it.items.isNotEmpty() }
    LaunchedEffect(actualEnabled) { if (!actualEnabled) expanded = false }
    val haptic = LocalHapticFeedback.current
    val toggle = {
        expanded = !expanded
        if (expanded) {
            holdDown = true
            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
        }
    }
    Box(modifier) {
        val anchor = if (backdrop != null) rememberGlassPopupAnchor() else null
        val topBarSize = LocalTopBarButtonSize.current
        val size = if (topBarSize.isSpecified) topBarSize else maxOf(minWidth, minHeight)
        val trigger = if (anchor != null) Modifier.glassPopupAnchor(anchor, cornerRadius = size / 2) else Modifier
        val icon: @Composable () -> Unit = {
            if (anchor == null) content()
            else Box(Modifier.glassPopupAnchorContent(anchor), propagateMinConstraints = true) { content() }
        }
        if (topBarSize.isSpecified) {
            MiuixTopBarIconButton(
                onClick = toggle,
                modifier = trigger,
                enabled = actualEnabled,
                holdDownState = holdDown,
                minWidth = minWidth,
                minHeight = minHeight,
                content = icon,
            )
        } else if (anchor != null && buttonBackdrop != null) {
            MiuixGlassIconButton(
                onClick = toggle,
                modifier = trigger,
                enabled = actualEnabled,
                backdrop = buttonBackdrop,
                size = size,
                content = icon,
            )
        } else {
            val disabledAlpha = if (backdrop == null) 1f else 0.38f
            IconButton(
                onClick = toggle,
                modifier = if (actualEnabled) trigger else trigger.alpha(disabledAlpha).semantics {
                    role = Role.Button
                    disabled()
                },
                enabled = actualEnabled,
                holdDownState = holdDown,
                minWidth = minWidth,
                minHeight = minHeight,
                content = icon,
            )
        }
        val show = expanded && actualEnabled
        if (anchor == null) {
            MiuixCascadingListPopup(
                show = show,
                entries = entries,
                onDismissRequest = { expanded = false },
                onDismissFinished = { holdDown = false },
                collapseOnSelection = collapseOnSelection,
                useWindowHost = useWindowHost,
            )
            return@Box
        }
        MiuixGlassPopupHost(
            show = show,
            renderInRootScaffold = !useWindowHost,
            onDismissFinished = { holdDown = false },
        ) { panel ->
            GlassIconDropdownMenu(
                show = show,
                onDismissRequest = { expanded = false },
                anchor = anchor,
                anchorContent = content,
                entries = entries,
                backdrop = backdrop,
                modifier = panel,
                collapseOnSelection = collapseOnSelection,
            )
        }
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
    buttonBackdrop: Backdrop? = null,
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
        buttonBackdrop = buttonBackdrop,
        content = content,
    )
}
