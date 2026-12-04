package com.lonx.lyrico.ui.components.fab

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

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
        modifier = modifier
            .height(style.itemHeight)
            .clip(RoundedCornerShape(14.dp)),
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
