package com.lonx.lyrico.ui.components.library

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.entity.AlbumEntity
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.library.sortableAlbumYear
import com.lonx.lyrico.ui.components.cover.CoverImage
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.Icon as SaltIcon
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon

private val AlbumCoverRadius = 16.dp
private val AlbumPressPadding = 4.dp
internal val AlbumPressRadius = AlbumCoverRadius + AlbumPressPadding

// 竖排按压底色借用相邻专辑间的 12dp 留白，封面、文字和网格行高保持原位。
internal val AlbumPressBounds = Modifier.layout { measurable, constraints ->
    val inset = AlbumPressPadding.roundToPx()
    val extra = inset * 2
    val card = measurable.measure(constraints.offset(horizontal = extra, vertical = extra))
    layout(card.width - extra, card.height - extra) { card.place(-inset, -inset) }
}

@Composable
internal fun AlbumGridItem(
    album: AlbumEntity,
    columns: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    val view = LocalView.current
    val onLongPress = onLongClick?.let { action ->
        {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            action()
        }
    }
    val content: @Composable (Boolean) -> Unit = { horizontal ->
        when (LocalUiEngine.current) {
            UiEngine.MIUIX -> AlbumGridItemMiuix(album, horizontal, onClick, onLongPress)
            UiEngine.SALT -> AlbumGridItemSalt(album, horizontal, onClick, onLongPress)
        }
    }
    if (columns == 2) {
        BoxWithConstraints(modifier.fillMaxWidth()) {
            // 横排需留出封面、边距和至少五个汉字的宽度。分屏或大字号时把文字移到图下。
            val labelWidth = with(LocalDensity.current) { 15.sp.toDp() * 5 }
            content(maxWidth >= 76.dp + labelWidth)
        }
    } else {
        Box(modifier.fillMaxWidth()) { content(false) }
    }
}

@Composable
internal fun AlbumGridItemContent(
    album: AlbumEntity,
    horizontal: Boolean,
    titleStyle: TextStyle,
    summaryStyle: TextStyle,
) {
    if (horizontal) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 6.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AlbumArtwork(album, Modifier.size(52.dp), horizontal = true)
            AlbumLabels(album, titleStyle, summaryStyle, Modifier.weight(1f))
        }
    } else {
        Column(Modifier.fillMaxWidth().padding(AlbumPressPadding), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AlbumArtwork(album, Modifier.fillMaxWidth().aspectRatio(1f), horizontal = false)
            AlbumLabels(album, titleStyle, summaryStyle, Modifier.padding(horizontal = 3.dp))
        }
    }
}

@Composable
private fun AlbumArtwork(album: AlbumEntity, modifier: Modifier, horizontal: Boolean) {
    CoverImage(
        uri = album.coverSongUri,
        lastModified = album.coverSongLastModified,
        modifier = modifier,
        shape = RoundedCornerShape(if (horizontal) 10.dp else AlbumCoverRadius),
        placeholder = { AlbumPlaceholder() },
    )
}

@Composable
internal fun AlbumPlaceholder() {
    val modifier = Modifier.fillMaxSize(0.42f)
    val tint = libraryItemPalette().secondary
    when (LocalUiEngine.current) {
        UiEngine.MIUIX -> MiuixIcon(
            imageVector = LucideIcons.Disc,
            contentDescription = null,
            tint = tint,
            modifier = modifier,
        )
        UiEngine.SALT -> SaltIcon(
            painter = rememberVectorPainter(LucideIcons.Disc),
            contentDescription = null,
            tint = tint,
            modifier = modifier,
        )
    }
}

@Composable
private fun AlbumLabels(
    album: AlbumEntity,
    titleStyle: TextStyle,
    summaryStyle: TextStyle,
    modifier: Modifier,
) {
    val secondary = libraryItemPalette().secondary
    val songCount = stringResource(R.string.song_count, album.songCount)
    val year = album.year.sortableAlbumYear()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        LibraryItemText(
            text = album.name.ifBlank { stringResource(R.string.unknown_album) },
            style = titleStyle,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        LibraryItemText(
            text = album.albumArtist?.takeIf { it.isNotBlank() } ?: stringResource(R.string.unknown_album_artist),
            color = secondary,
            style = summaryStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            LibraryItemText(
                text = songCount,
                color = secondary,
                style = summaryStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (year != null) {
                LibraryItemText(text = year.toString(), color = secondary, style = summaryStyle, maxLines = 1)
            }
        }
    }
}
