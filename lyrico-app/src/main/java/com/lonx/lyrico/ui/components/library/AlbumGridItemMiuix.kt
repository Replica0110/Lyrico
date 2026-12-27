package com.lonx.lyrico.ui.components.library

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.data.db.entity.AlbumEntity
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
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = if (horizontal) 16.dp else 0.dp,
        colors = if (horizontal) {
            CardDefaults.defaultColors()
        } else {
            CardDefaults.defaultColors(color = Color.Transparent, contentColor = MiuixTheme.colorScheme.onSurface)
        },
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = onClick,
        onLongPress = onLongPress,
    ) {
        AlbumGridItemContent(
            album = album,
            horizontal = horizontal,
            titleStyle = MiuixTheme.textStyles.body2,
            summaryStyle = MiuixTheme.textStyles.footnote1.copy(fontSize = 12.sp),
        )
    }
}
