package com.lonx.lyrico.ui.components.album

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.lonx.lyrico.data.db.entity.AlbumEntity
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine

@Composable
fun AlbumListItem(
    album: AlbumEntity,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> AlbumListItemSalt(album, modifier, trailingContent, onClick)
        UiEngine.MIUIX -> AlbumListItemMiuix(album, modifier, trailingContent, onClick)
    }
}
