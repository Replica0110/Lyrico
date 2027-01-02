package com.lonx.lyrico.ui.screens.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lonx.lyrico.data.db.entity.ArtistEntity
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.song.library.ArtistSortBy
import com.lonx.lyrico.data.song.library.ArtistSortInfo
import com.lonx.lyrico.data.song.library.LibraryIndexRepository
import com.lonx.lyrico.data.song.library.SortOrder
import com.lonx.lyrico.data.song.scan.LibraryScanManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ArtistLibraryViewModel(
    private val libraryIndexRepository: LibraryIndexRepository,
    private val libraryScanManager: LibraryScanManager,
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    val scanState = libraryScanManager.state
    internal val page: StateFlow<LibraryPageState<ArtistEntity, ArtistSortInfo>> =
        combine(
            libraryIndexRepository.observeArtists(),
            settingsRepository.artistSortInfo.distinctUntilChanged()
        ) { artists, sort ->
            val sorted = when (sort.sortBy) {
                ArtistSortBy.NAME -> artists.sortedWith(
                    compareBy<ArtistEntity> { it.sortKey }.thenBy { it.name }
                )
                ArtistSortBy.SONG_COUNT -> artists.sortedWith(
                    compareBy<ArtistEntity> { it.songCount }.thenBy { it.sortKey }.thenBy { it.name }
                )
                ArtistSortBy.ALBUM_COUNT -> artists.sortedWith(
                    compareBy<ArtistEntity> { it.albumCount }.thenBy { it.sortKey }.thenBy { it.name }
                )
            }
            val items = if (sort.order == SortOrder.ASC) sorted else sorted.asReversed()
            LibraryPageState(items, sort)
        }.flowOn(Dispatchers.Default).libraryPageState(viewModelScope, scanState, ArtistSortInfo())

    val artistCoverCandidates = libraryIndexRepository
        .observeArtistCoverCandidates()
        .whileLibraryIdle(scanState)
        .map { candidates -> candidates.groupBy { it.artistId } }
        .flowOn(Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyMap()
        )

    fun onSortByChange(sortBy: ArtistSortBy) {
        viewModelScope.launch { settingsRepository.saveArtistSortBy(sortBy) }
    }

    fun onSortOrderChange(order: SortOrder) {
        viewModelScope.launch { settingsRepository.saveArtistSortOrder(order) }
    }

    fun refreshSongs(): Job {
        return libraryScanManager.scanAll {
            libraryIndexRepository.rebuildArtistIndex()
        }
    }
}

