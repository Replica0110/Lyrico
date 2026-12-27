package com.lonx.lyrico.ui.screens.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.library.LibraryItemText
import com.lonx.lyrico.ui.components.library.libraryItemPalette
import com.lonx.lyrico.ui.components.text.AppText
import com.lonx.lyrico.ui.components.text.AppTextTone
import com.lonx.lyrico.ui.theme.LocalUiEngine
import java.util.Locale

@Composable
private fun LibraryDetailHeader(
    name: String,
    size: Dp,
    artwork: @Composable (Modifier) -> Unit,
    metadata: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        artwork(Modifier.size(size))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AppText(
                text = name,
                modifier = Modifier.semantics { heading() },
                tone = AppTextTone.Title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            metadata()
        }
    }
}

@Composable
internal fun ArtistDetailHeader(
    name: String,
    songCount: Int,
    albumCount: Int,
    artwork: @Composable (Modifier) -> Unit,
) {
    val salt = LocalUiEngine.current == UiEngine.SALT
    LibraryDetailHeader(name, if (salt) 80.dp else 72.dp, artwork) {
        if (salt) {
            AppText(
                text = stringResource(R.string.album_song_count, albumCount, songCount),
                tone = AppTextTone.Secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            LibraryItemText(text = stringResource(R.string.song_count, songCount), fontSize = 12.sp)
            LibraryItemText(text = stringResource(R.string.album_count, albumCount), fontSize = 12.sp)
        }
    }
}

@Composable
internal fun AlbumDetailHeader(
    name: String,
    subtitle: String,
    songs: List<SongListRow>,
    year: Int?,
    artwork: @Composable (Modifier) -> Unit,
) {
    val duration = remember(songs) { songs.totalDuration() }
    val palette = libraryItemPalette()
    LibraryDetailHeader(name, 96.dp, artwork) {
        LibraryItemText(
            text = subtitle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = palette.secondary,
            fontSize = 15.sp,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            LibraryItemText(
                text = stringResource(R.string.song_count, songs.size),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = palette.accent,
            )
            if (year != null) {
                LibraryItemText(text = year.toString(), fontSize = 13.sp, color = palette.secondary)
            }
        }
        if (duration != null) {
            LibraryItemText(text = duration, fontSize = 13.sp, color = palette.secondary)
        }
    }
}

internal class DiscSection(val number: Int?, val songs: List<SongListRow>)

// DAO 已按碟号和音轨排序。保留返回顺序，缺失或非正数碟号单独归组。
internal fun albumDiscSections(songs: List<SongListRow>): List<DiscSection> =
    songs.groupBy { song -> song.discNumber?.takeIf { it > 0 } }
        .map { (number, tracks) -> DiscSection(number, tracks) }

internal fun List<SongListRow>.totalDuration(): String? {
    val seconds = sumOf { it.durationMilliseconds.coerceAtLeast(0).toLong() } / 1000
    return when {
        seconds == 0L -> null
        seconds < 3600L -> String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60)
        else -> String.format(Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
    }
}

@Composable
internal fun AlbumDiscHeader(section: DiscSection) {
    val duration = remember(section) { section.songs.totalDuration() }
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LibraryItemText(
            text = section.number?.let { stringResource(R.string.album_disc_title, it) }
                ?: stringResource(R.string.album_disc_unspecified),
            modifier = Modifier.weight(1f).semantics { heading() },
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
        )
        LibraryItemText(
            text = stringResource(R.string.song_count, section.songs.size),
            color = libraryItemPalette().secondary,
            fontSize = 13.sp,
        )
        if (duration != null) {
            LibraryItemText(text = duration, color = libraryItemPalette().secondary, fontSize = 13.sp)
        }
    }
}
