@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.library

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.data.db.entity.AlbumEntity
import com.moriafly.salt.ui.Card
import com.moriafly.salt.ui.CardDefaults
import com.moriafly.salt.ui.SaltTheme

@Composable
internal fun AlbumGridItemSalt(
    album: AlbumEntity,
    horizontal: Boolean,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
) {
    val bounds = if (horizontal) {
        Modifier.clip(CardDefaults.shape)
    } else {
        AlbumPressBounds.clip(RoundedCornerShape(AlbumPressRadius))
    }
    val modifier = Modifier.fillMaxWidth().then(bounds)
        .combinedClickable(onClick = onClick, onLongClick = onLongPress)
    val content: @Composable () -> Unit = {
        AlbumGridItemContent(
            album = album,
            horizontal = horizontal,
            titleStyle = SaltTheme.textStyles.main.copy(fontSize = 15.sp),
            summaryStyle = SaltTheme.textStyles.sub.copy(fontSize = 12.sp),
        )
    }
    if (horizontal) {
        Card(modifier = modifier) { content() }
    } else {
        Box(modifier) { content() }
    }
}
