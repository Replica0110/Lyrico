package com.lonx.lyrico.ui.screens.artist


import androidx.compose.foundation.pager.PagerState
import com.lonx.lyrico.data.artwork.CoverCandidate
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.db.entity.AlbumEntity
import com.lonx.lyrico.data.db.entity.ArtistEntity
import com.lonx.lyrico.ui.components.bar.SelectionTopBarState
internal class ArtistDetailLayoutState(
    val artist: ArtistEntity?,
    val artistName: String,
    val songs: List<SongListRow>,
    val albums: List<AlbumEntity>,
    val isSelectionMode: Boolean,
    val selectedSongUris: Set<String>,
    val swipeSelectionLabel: String,
    val swipeSelectionSecondaryLabel: String?,
    val selection: SelectionTopBarState?,
    val pagerState: PagerState,
)

internal class ArtistDetailActions(
    val onBack: () -> Unit,
    val onTabSelected: (Int) -> Unit,
    val onAvatarClick: () -> Unit,
    val onSongClick: (SongListRow) -> Unit,
    val onToggleSelection: (SongListRow) -> Unit,
    val onSwipeSelection: (SongListRow) -> Unit,
    val onShowSongMenu: (SongListRow) -> Unit,
    val onAlbumClick: (AlbumEntity) -> Unit,
    val onAlbumActionClick: (AlbumEntity) -> Unit,
    val onSelectAll: () -> Unit,
    val onDeselectAll: () -> Unit,
    val onCloseSelection: () -> Unit,
)

internal fun ArtistEntity.coverCandidates(songs: List<SongListRow>): List<CoverCandidate> =
    songs.map { song -> CoverCandidate(uri = song.uri.let(android.net.Uri::parse), lastUpdate = song.fileLastModified) }
