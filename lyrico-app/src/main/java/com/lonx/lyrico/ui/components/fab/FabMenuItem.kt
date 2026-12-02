package com.lonx.lyrico.ui.components.fab

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine

@Composable
fun FabMenuItem(
    modifier: Modifier = Modifier,
    label: String,
    icon: ImageVector,
    enabled: Boolean = true,
    style: ExpandableFabMenuStyle = ExpandableFabMenuStyle.default(),
    onClick: () -> Unit,
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> FabMenuItemSalt(modifier, label, icon, enabled, style, onClick)
        UiEngine.MIUIX -> FabMenuItemMiuix(modifier, label, icon, enabled, style, onClick)
    }
}
