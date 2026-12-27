package com.lonx.lyrico.ui.components.artist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.audiotag.model.AudioPictureType
import com.lonx.lyrico.R
import com.lonx.lyrico.data.artwork.CoverCandidate
import com.lonx.lyrico.data.db.entity.ArtistEntity
import com.lonx.lyrico.ui.components.cover.CoverImage
import com.lonx.lyrico.ui.components.library.libraryItemPalette
import java.text.BreakIterator
import com.lonx.lyrico.ui.components.library.LibraryItemText as Text

@Composable
fun ArtistListItemContent(
    artist: ArtistEntity,
    modifier: Modifier = Modifier,
    coverCandidates: List<CoverCandidate> = emptyList(),
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val palette = libraryItemPalette()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val name = artist.name.ifBlank { stringResource(R.string.unknown_artist) }
        CoverImage(
            uri = artist.coverSongUri,
            lastModified = artist.coverSongLastModified,
            modifier = Modifier.size(52.dp),
            shape = CircleShape,
            pictureType = AudioPictureType.Artist,
            fallbackPictureTypes = listOf(
                AudioPictureType.LeadArtist,
                AudioPictureType.Band
            ),
            fallbackToAny = true,
            candidates = coverCandidates,
            artistName = artist.name,
            placeholder = { ArtistInitial(name) },
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = name,
                maxLines = 1,
                fontWeight = FontWeight.Medium,
                overflow = TextOverflow.Ellipsis,
                fontSize = 16.sp
            )

            Text(
                text = stringResource(R.string.album_song_count, artist.albumCount, artist.songCount),
                color = palette.secondary,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        trailingContent?.let {
            Box(
                modifier = Modifier.size(44.dp),
                contentAlignment = Alignment.Center
            ) {
                trailingContent()
            }
        }
    }
}

@Composable
internal fun ArtistInitial(artistName: String) {
    val palette = libraryItemPalette()
    val initial = remember(artistName) { artistInitial(artistName) }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.accent.copy(alpha = 0.1f))
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        val size = with(LocalDensity.current) { (minOf(maxWidth, maxHeight) * 0.43f).toSp() }
        Text(
            text = initial,
            style = TextStyle(fontSize = size),
            color = palette.accent,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

internal fun artistInitial(name: String): String {
    val text = name.trimStart()
    if (text.isEmpty()) return ""
    val characters = BreakIterator.getCharacterInstance()
    characters.setText(text)
    return text.substring(0, characters.next())
}
