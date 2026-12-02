package com.lonx.lyrico.ui.components.button

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton

@Composable
internal fun AppIconButtonMiuix(
    icon: ImageVector,
    description: String?,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        Icon(icon, description)
    }
}
