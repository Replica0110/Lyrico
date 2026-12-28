package com.lonx.lyrico.ui.screens.playback

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.ui.components.icons.LucideIcons

@Composable
internal fun PlaybackIconButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    // Lucide 的叉号只有 14 格宽，加减号只有 16 格宽，补偿留白后与圆形图标视觉等大。
    val size = when (icon) {
        LucideIcons.Close -> 30.dp
        LucideIcons.Check, LucideIcons.Minus, LucideIcons.Plus -> 28.dp
        else -> 24.dp
    }
    Box(
        modifier.size(48.dp).clip(CircleShape).clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            icon, label, Modifier.size(size),
            colorFilter = ColorFilter.tint(if (enabled) tint else tint.copy(alpha = 0.3f)),
        )
    }
}
