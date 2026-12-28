package com.lonx.lyrico.ui.components.fab

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication

@Composable
internal fun FabMenuItemMiuix(
    modifier: Modifier = Modifier,
    label: String,
    icon: ImageVector,
    iconTint: Color? = null,
    enabled: Boolean = true,
    style: ExpandableFabMenuStyle = ExpandableFabMenuStyle.default(),
    onClick: () -> Unit,
) {
    val contentColor = if (enabled) style.itemContentColor else style.itemDisabledContentColor
    val resolvedIconTint = if (enabled) (iconTint ?: style.itemContentColor) else style.itemDisabledContentColor
    BasicComponent(
        modifier = modifier,
        enabled = enabled,
        startAction = {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = resolvedIconTint,
                modifier = Modifier.size(style.itemIconSize),
            )
        },
        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
        onClick = onClick,
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.main,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// Adapted from RC06 GlassPopupItem, which shares one tint between the icon and label.
// Copyright 2026, compose-miuix-ui contributors
// SPDX-License-Identifier: Apache-2.0
@Composable
internal fun GlassFabMenuItemMiuix(
    modifier: Modifier,
    label: String,
    icon: ImageVector,
    iconTint: Color?,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val defaults = GlassPopupDefaults
    val pressed = defaults.itemPressedColor()
    val indication = remember(pressed) {
        MiuixIndication(color = pressed.copy(alpha = 1f), pressAlpha = pressed.alpha)
    }
    val contentColor = MiuixTheme.colorScheme.onSurfaceContainer
    val labelColor = if (enabled) contentColor else contentColor.copy(alpha = 0.4f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = defaults.ItemMinHeight)
            .padding(horizontal = defaults.ItemPressInset)
            .squircleClip(defaults.ItemPressRadius)
            .selectable(
                selected = false,
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = indication,
                onClick = onClick,
            )
            .padding(
                horizontal = defaults.ItemPaddingHorizontal - defaults.ItemPressInset,
                vertical = defaults.ItemPaddingVertical,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.padding(end = defaults.ItemIconGap).size(
                width = maxOf(defaults.ItemIconSize, icon.defaultWidth),
                height = maxOf(defaults.ItemIconSize, icon.defaultHeight),
            ),
            tint = if (enabled) iconTint ?: contentColor else labelColor,
        )
        // Keep the same trailing space as the native item's hidden checkmark.
        Text(
            text = label,
            modifier = Modifier.weight(1f).padding(end = defaults.ItemIconGap + defaults.ItemTickSize),
            fontSize = MiuixTheme.textStyles.body1.fontSize,
            fontWeight = FontWeight.Medium,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
