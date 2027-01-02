package com.lonx.lyrico.ui.screens.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lonx.lyrico.data.db.entity.AlbumEntity
import com.lonx.lyrico.data.settings.SettingsDefaults
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.song.library.AlbumSortBy
import com.lonx.lyrico.data.song.library.AlbumSortInfo
import com.lonx.lyrico.data.song.library.LibraryIndexRepository
import com.lonx.lyrico.data.song.library.SortOrder
import com.lonx.lyrico.data.song.library.sortableAlbumYear
import com.lonx.lyrico.data.song.scan.LibraryScanManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AlbumLibraryViewModel(
    private val libraryIndexRepository: LibraryIndexRepository,
    private val libraryScanManager: LibraryScanManager,
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    val gridColumns = settingsRepository.albumGridColumns
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsDefaults.ALBUM_GRID_COLUMNS)

    val scanState = libraryScanManager.state
    internal val page: StateFlow<LibraryPageState<AlbumEntity, AlbumSortInfo>> =
        combine(
            libraryIndexRepository.observeAlbums(),
            settingsRepository.albumSortInfo.distinctUntilChanged()
        ) { albums, sort ->
            val sorted = when (sort.sortBy) {
                AlbumSortBy.NAME -> albums.sortedWith(
                    compareBy<AlbumEntity> { it.sortKey }.thenBy { it.name }
                )

                AlbumSortBy.ALBUM_ARTIST -> albums.sortedWith(
                    compareBy<AlbumEntity> { it.albumArtist.orEmpty().uppercase() }
                        .thenBy { it.sortKey }
                        .thenBy { it.name }
                )

                AlbumSortBy.SONG_COUNT -> albums.sortedWith(
                    compareBy<AlbumEntity> { it.songCount }
                        .thenBy { it.sortKey }
                        .thenBy { it.name }
                )
                AlbumSortBy.YEAR -> {
                    val comparator = if (sort.order == SortOrder.ASC) {
                        compareBy<AlbumEntity> { it.year.sortableAlbumYear() ?: Int.MAX_VALUE }
                            .thenBy { it.sortKey }
                            .thenBy { it.name }
                    } else {
                        compareBy<AlbumEntity> { it.year.sortableAlbumYear() == null }
                            .thenByDescending { it.year.sortableAlbumYear() ?: Int.MIN_VALUE }
                            .thenBy { it.sortKey }
                            .thenBy { it.name }
                    }
                    return@combine LibraryPageState(albums.sortedWith(comparator), sort)
                }
            }
            val items = if (sort.order == SortOrder.ASC) sorted else sorted.asReversed()
            LibraryPageState(items, sort)
        }.flowOn(Dispatchers.Default).libraryPageState(viewModelScope, scanState, AlbumSortInfo())

    fun onSortByChange(sortBy: AlbumSortBy) {
        viewModelScope.launch { settingsRepository.saveAlbumSortBy(sortBy) }
    }

    fun onSortOrderChange(order: SortOrder) {
        viewModelScope.launch { settingsRepository.saveAlbumSortOrder(order) }
    }

    fun setGridColumns(columns: Int) {
        viewModelScope.launch {
            settingsRepository.saveAlbumGridColumns(columns)
        }
    }

    fun refreshSongs(): Job {
        return libraryScanManager.scanAll {
            libraryIndexRepository.rebuildAlbumIndex()
        }
    }
}

