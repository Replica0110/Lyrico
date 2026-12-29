package com.lonx.lyrico.ui.components.fab

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassFloatingActionButton
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.glass.GlassTransformPopup
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent

@Composable
internal fun GlassFabButtonMiuix(
    anchor: GlassPopupAnchor,
    backdrop: Backdrop,
    style: ExpandableFabMenuStyle,
    enabled: Boolean,
    expanded: Boolean,
    onExpand: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    // GlassFloatingActionButton 没有 enabled 参数，触发回调和无障碍状态都要跟随页面。
    GlassFloatingActionButton(
        onClick = {
            if (enabled && !expanded) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onExpand()
            }
        },
        modifier = Modifier.glassPopupAnchor(anchor, style.mainFabSize / 2, floating = true)
            .then(
                when {
                    expanded -> Modifier.clearAndSetSemantics {}
                    !enabled -> Modifier.graphicsLayer { alpha = 0.38f }.semantics { disabled() }
                    else -> Modifier
                }
            ),
        backdrop = backdrop,
        size = style.mainFabSize,
    ) {
        CollapsedFabIcon(style, Modifier.glassPopupAnchorContent(anchor))
    }
}

@Composable
internal fun BoxScope.GlassFabPopupMiuix(
    anchor: GlassPopupAnchor,
    backdrop: Backdrop,
    style: ExpandableFabMenuStyle,
    expanded: Boolean,
    horizontalAlignment: Alignment.Horizontal,
    onDismiss: () -> Unit,
    menuContent: @Composable ColumnScope.() -> Unit,
) {
    GlassTransformPopup(
        show = expanded,
        onDismissRequest = onDismiss,
        anchor = anchor,
        backdrop = backdrop,
        anchorContent = { CollapsedFabIcon(style, Modifier.clearAndSetSemantics {}) },
        horizontalAlignment = horizontalAlignment,
        sizing = GlassPopupSizing(
            minWidth = style.expandedWidth,
            maxWidth = style.expandedWidth,
            maxHeight = style.maxExpandedHeight,
        ),
        cornerRadius = style.cornerRadius,
        contentPadding = style.contentPadding,
        content = menuContent,
    )
}
