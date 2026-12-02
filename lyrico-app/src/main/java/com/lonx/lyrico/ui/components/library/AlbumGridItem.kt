package com.lonx.lyrico.ui.components.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.cover.CoverImage
import com.lonx.lyrico.ui.components.library.LibraryItemText as Text
import com.lonx.lyrico.ui.theme.LocalUiEngine

data class AlbumGridTextStyle(
    val title: TextStyle,
    val summary: TextStyle,
    val titleMaxLines: Int
)
@Composable
fun rememberAlbumGridTextStyle(columns: Int): AlbumGridTextStyle = when (LocalUiEngine.current) {
    UiEngine.SALT -> rememberAlbumGridTextStyleSalt(columns)
    UiEngine.MIUIX -> rememberAlbumGridTextStyleMiuix(columns)
}

@Composable
fun AlbumGridItem(
    albumName: String,
    summary: String,
    coverUri: String?,
    coverLastModified: Long,
    titleStyle: TextStyle,
    summaryStyle: TextStyle,
    titleMaxLines: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    LibraryAlbumSurface(modifier, onClick, onLongClick) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                CoverImage(
                    uri = coverUri,
                    lastModified = coverLastModified,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(8.dp)),
                    shape = RoundedCornerShape(8.dp)
                )

                Text(
                    text = albumName,
                    style = titleStyle,
                    fontWeight = FontWeight.Bold,
                    maxLines = titleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp)
                )

                Text(
                    text = summary,
                    color = libraryItemPalette().secondary,
                    style = summaryStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
    }
}
