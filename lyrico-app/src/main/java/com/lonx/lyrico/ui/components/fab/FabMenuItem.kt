package com.lonx.lyrico.ui.components.fab

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine

@Composable
fun FabMenuItem(
    modifier: Modifier = Modifier,
    label: String,
    icon: ImageVector,
    iconTint: Color? = null,
    enabled: Boolean = true,
    style: ExpandableFabMenuStyle = ExpandableFabMenuStyle.default(),
    onClick: () -> Unit,
) {
    if (LocalUiEngine.current == UiEngine.MIUIX && LocalGlassFabSurfaceMiuix.current != null) {
        GlassFabMenuItemMiuix(modifier, label, icon, iconTint, enabled, onClick)
        return
    }
    val itemModifier = modifier
        .fillMaxWidth()
        .height(style.itemHeight)
        .clip(RoundedCornerShape(14.dp))
    when (LocalUiEngine.current) {
        UiEngine.SALT -> FabMenuItemSalt(itemModifier, label, icon, iconTint, enabled, style, onClick)
        UiEngine.MIUIX -> FabMenuItemMiuix(itemModifier, label, icon, iconTint, enabled, style, onClick)
    }
}
