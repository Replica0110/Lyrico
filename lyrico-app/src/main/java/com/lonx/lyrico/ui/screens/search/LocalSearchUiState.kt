package com.lonx.lyrico.ui.screens.search

import com.lonx.lyrico.data.db.dao.SongMetadataRow
import com.lonx.lyrico.data.db.entity.AlbumEntity
import com.lonx.lyrico.data.db.entity.ArtistEntity
import com.lonx.lyrico.data.song.search.LocalLyricSearchResult
import com.lonx.lyrico.data.song.search.LyricIndexState

data class LocalSearchUiState(
    val query: String = "",
    val isSearching: Boolean = false,
    val lyricSearchEnabled: Boolean = false,
    val lyricIndex: LyricIndexState = LyricIndexState.Idle,
    val songs: List<SongMetadataRow> = emptyList(),
    val albums: List<AlbumEntity> = emptyList(),
    val artists: List<ArtistEntity> = emptyList(),
    val lyricMatches: List<LocalLyricSearchResult> = emptyList()
)
