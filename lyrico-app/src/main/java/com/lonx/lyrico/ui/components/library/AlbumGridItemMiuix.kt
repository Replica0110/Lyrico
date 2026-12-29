package com.lonx.lyrico.ui.components.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.data.db.entity.AlbumEntity
import com.lonx.lyrico.ui.components.card.miuixListCardColor
import com.lonx.lyrico.ui.components.card.miuixListCardEdge
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
internal fun AlbumGridItemMiuix(
    album: AlbumEntity,
    horizontal: Boolean,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
) {
    Card(
        modifier = Modifier.fillMaxWidth().then(if (horizontal) Modifier else AlbumPressBounds),
        cornerRadius = if (horizontal) 16.dp else AlbumPressRadius,
        colors = if (horizontal) {
            CardDefaults.defaultColors(color = miuixListCardColor())
        } else {
            CardDefaults.defaultColors(color = Color.Transparent, contentColor = MiuixTheme.colorScheme.onSurface)
        },
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = onClick,
        onLongPress = onLongPress,
    ) {
        // 让描边与内容一起参与原生按压缩放。竖排网格始终不画卡片底。
        Box(if (horizontal) Modifier.miuixListCardEdge(16.dp) else Modifier) {
            AlbumGridItemContent(
                album = album,
                horizontal = horizontal,
                titleStyle = MiuixTheme.textStyles.body2,
                summaryStyle = MiuixTheme.textStyles.footnote1.copy(fontSize = 12.sp),
            )
        }
    }
}
