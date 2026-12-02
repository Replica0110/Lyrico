@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.plugin

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.moriafly.salt.ui.Icon
import com.moriafly.salt.ui.SaltTheme

@Composable
internal fun PluginIconSalt(
    iconPath: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    PluginIconFrame(
        iconPath = iconPath,
        contentDescription = contentDescription,
        modifier = modifier,
        size = size,
        background = SaltTheme.colors.subBackground,
    ) {
        Icon(
            painter = rememberVectorPainter(LucideIcons.Settings),
            contentDescription = contentDescription,
            modifier = Modifier.size(size * 0.62f),
            tint = SaltTheme.colors.subText,
        )
    }
}
