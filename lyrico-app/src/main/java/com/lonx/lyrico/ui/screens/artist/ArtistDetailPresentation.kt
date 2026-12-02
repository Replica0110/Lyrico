package com.lonx.lyrico.ui.screens.artist


import androidx.compose.foundation.pager.PagerState
import com.lonx.lyrico.data.artwork.CoverCandidate
import com.lonx.lyrico.data.db.entity.AlbumEntity
import com.lonx.lyrico.data.db.entity.ArtistEntity
import com.lonx.lyrico.data.db.entity.SongEntity
import com.lonx.lyrico.ui.components.bar.SelectionTopBarState
internal class ArtistDetailLayoutState(
    val artist: ArtistEntity?,
    val artistName: String,
    val songs: List<SongEntity>,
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
    val onSongClick: (SongEntity) -> Unit,
    val onToggleSelection: (SongEntity) -> Unit,
    val onSwipeSelection: (SongEntity) -> Unit,
    val onShowSongMenu: (SongEntity) -> Unit,
    val onAlbumClick: (AlbumEntity) -> Unit,
    val onAlbumActionClick: (AlbumEntity) -> Unit,
    val onSelectAll: () -> Unit,
    val onDeselectAll: () -> Unit,
    val onCloseSelection: () -> Unit,
)

internal fun ArtistEntity.coverCandidates(songs: List<SongEntity>): List<CoverCandidate> =
    songs.map { song -> CoverCandidate(uri = song.uri.let(android.net.Uri::parse), lastUpdate = song.fileLastModified) }
