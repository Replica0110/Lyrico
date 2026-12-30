package com.lonx.lyrico.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.metadata.StandardPluginField
import com.lonx.lyrico.data.song.search.SongSearchResult
import com.lonx.lyrico.ui.components.image.PreviewableImage
import com.lonx.lyrico.ui.components.image.rememberTintedPainter
import com.lonx.lyrico.ui.theme.LyricoColors

@Composable
internal fun SearchResultContent(
    song: SongSearchResult,
    showCover: Boolean,
    onClick: () -> Unit,
    titleStyle: TextStyle,
    detailStyle: TextStyle,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showCover) SearchResultCover(song, onClick)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    song.title, Modifier.weight(1f), style = titleStyle,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                BasicText(
                    song.pluginName.ifBlank { song.pluginId },
                    Modifier.widthIn(max = 104.dp)
                        .background(accent.copy(alpha = 0.12f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    style = detailStyle.copy(color = accent, fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            val duration = formatSearchResultDuration(song.duration)
            if (song.artist.isNotBlank() || duration.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (song.artist.isNotBlank()) {
                        BasicText(
                            song.artist, Modifier.weight(1f),
                            style = detailStyle.copy(
                                fontSize = 13.sp, fontWeight = FontWeight.Medium,
                                color = lerp(titleStyle.color, detailStyle.color, 0.45f),
                            ),
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (duration.isNotEmpty()) {
                        BasicText(
                            duration, Modifier.widthIn(max = 124.dp),
                            style = detailStyle.copy(fontFeatureSettings = "tnum"),
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (song.album.isNotBlank()) {
                BasicText(song.album, style = detailStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            SearchResultMetadata(song, detailStyle)
        }
    }
}

@Composable
private fun SearchResultMetadata(song: SongSearchResult, style: TextStyle) {
    val disc = song.fields[StandardPluginField.DISC_NUMBER.key].orEmpty()
    val track = song.trackNumber.ifBlank { song.fields[StandardPluginField.TRACK_NUMBER.key].orEmpty() }
    val trackInfo = when {
        track.isNotBlank() && disc.isNotBlank() -> stringResource(R.string.search_result_track_of_disc, track, disc)
        track.isNotBlank() -> stringResource(
            R.string.search_field_preview, stringResource(R.string.label_track_number), track,
        )
        disc.isNotBlank() -> stringResource(
            R.string.search_field_preview, stringResource(R.string.label_disc_number), disc,
        )
        else -> ""
    }
    if (song.date.isNotBlank() || trackInfo.isNotEmpty()) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (song.date.isNotBlank()) {
                BasicText(
                    song.date, Modifier.padding(end = 8.dp), style = style,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (trackInfo.isNotEmpty()) {
                BasicText(trackInfo, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SearchResultCover(song: SongSearchResult, onClick: () -> Unit) {
    val imageSize by rememberArtworkDimensions(song.picUrl)
    val placeholder = rememberTintedPainter(
        painterResource(R.drawable.ic_album_24dp), LyricoColors.coverPlaceholderIcon,
    )
    Box(Modifier.size(72.dp).clip(RoundedCornerShape(8.dp)).background(LyricoColors.coverPlaceholder)) {
        PreviewableImage(
            model = song.picUrl,
            onClick = onClick,
            contentDescription = song.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            placeholder = placeholder,
            error = placeholder,
        )
        imageSize?.let { (width, height) ->
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))),
                ).padding(top = 5.dp, bottom = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    "${width}×${height}",
                    style = TextStyle(color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun formatSearchResultDuration(durationMs: Long): String {
    if (durationMs <= 0L) return ""
    val totalSeconds = durationMs / 1000
    val seconds = totalSeconds % 60
    val totalMinutes = totalSeconds / 60
    val minutes = totalMinutes % 60
    val hours = totalMinutes / 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds)
    else "%d:%02d".format(totalMinutes, seconds)
}
