package com.lonx.lyrico.ui.components.song

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import coil3.compose.AsyncImage
import com.lonx.lyrico.R
import com.lonx.lyrico.data.artwork.CoverRequest
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.ui.components.image.rememberTintedPainter
import com.lonx.lyrico.ui.components.library.libraryItemPalette
import com.lonx.lyrico.ui.theme.LyricoColors
import com.lonx.lyrico.ui.components.library.LibraryItemText as Text

enum class SongListContext { Library, Artist, Album }

@SuppressLint("DefaultLocale")
@Composable
fun SongListItemContent(
    song: SongListRow,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null,
    previewLabel: String? = null,
    previewText: String? = null,
    previewMatchQuery: String? = null,
    context: SongListContext = SongListContext.Library,
) {
    val palette = libraryItemPalette()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(LyricoColors.coverPlaceholder)
        ) {
            AsyncImage(
                model = CoverRequest(song.uri.toUri(), song.fileLastModified),
                contentDescription = song.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                placeholder = rememberTintedPainter(
                    painter = painterResource(R.drawable.ic_album_24dp),
                    tint = LyricoColors.coverPlaceholderIcon
                ),
                error = rememberTintedPainter(
                    painter = painterResource(R.drawable.ic_album_24dp),
                    tint = LyricoColors.coverPlaceholderIcon
                )
            )

            if (context == SongListContext.Album) {
                val number = song.trackerNumber?.substringBefore('/')?.trim()?.takeIf(String::isNotEmpty)
                Text(
                    text = number ?: "—",
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .background(Color.Black.copy(alpha = 0.62f), RoundedCornerShape(bottomEnd = 6.dp))
                        .widthIn(min = 20.dp, max = 48.dp)
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.65f)
                            ),
                        )
                    )
            ) {
                Text(
                    text = song.fileName.substringAfterLast('.', "").uppercase(),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(bottom = 1.dp)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = song.title.takeIf { !it.isNullOrBlank() } ?: song.fileName,
                maxLines = 1,
                fontWeight = FontWeight.Bold,
                overflow = TextOverflow.Ellipsis,
                fontSize = 15.sp
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (context == SongListContext.Artist) {
                        song.album?.takeIf(String::isNotBlank) ?: stringResource(R.string.unknown_album)
                    } else {
                        song.artist?.takeIf(String::isNotBlank) ?: stringResource(R.string.unknown_artist)
                    },
                    color = palette.secondary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    fontWeight = FontWeight.Bold,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                if (context == SongListContext.Library && !song.album.isNullOrBlank()) {
                    Text(
                        text = " - ${song.album}",
                        color = palette.secondary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        fontWeight = FontWeight.Bold,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }
            previewText?.takeIf { it.isNotBlank() }?.let { preview ->
                Text(
                    text = highlightedLyricPreview(
                        text = previewLabel
                            ?.let { stringResource(R.string.search_field_preview, it, preview) }
                            ?: preview,
                        query = previewMatchQuery.orEmpty(),
                        highlightColor = palette.accent
                    ),
                    color = palette.secondary,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.Center
        ) {
            if (song.durationMilliseconds > 0) {
                val minutes = song.durationMilliseconds / 60000
                val seconds = (song.durationMilliseconds % 60000) / 1000
                Text(
                    text = String.format("%d:%02d", minutes, seconds),
                    color = palette.secondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (song.bitrate > 0) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${song.bitrate}kbps",
                    fontSize = 10.sp,
                    color = palette.secondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        trailingContent?.let {
            Box(
                modifier = Modifier.size(36.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                trailingContent()
            }
        }
    }
}

private fun highlightedLyricPreview(
    text: String,
    query: String,
    highlightColor: Color
) = buildAnnotatedString {
    val keyword = query.trim()
    if (keyword.isBlank()) {
        append(text)
        return@buildAnnotatedString
    }

    var startIndex = 0
    while (startIndex < text.length) {
        val matchIndex = text.indexOf(keyword, startIndex, ignoreCase = true)
        if (matchIndex < 0) {
            append(text.substring(startIndex))
            break
        }

        append(text.substring(startIndex, matchIndex))
        withStyle(
            SpanStyle(
                color = highlightColor,
                fontWeight = FontWeight.Bold
            )
        ) {
            append(text.substring(matchIndex, matchIndex + keyword.length))
        }
        startIndex = matchIndex + keyword.length
    }
}
