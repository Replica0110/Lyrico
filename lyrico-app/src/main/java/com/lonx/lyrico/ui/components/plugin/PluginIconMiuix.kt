package com.lonx.lyrico.ui.components.plugin

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.ui.components.icons.LucideIcons
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun PluginIconMiuix(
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
        background = MiuixTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
    ) {
        Icon(
            imageVector = LucideIcons.Settings,
            contentDescription = contentDescription,
            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
            modifier = Modifier.size(size * 0.62f),
        )
    }
}
