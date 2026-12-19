package com.lonx.lyrico.data.song.search

import com.lonx.lyrico.data.db.dao.AlbumSearchRow
import com.lonx.lyrico.data.db.dao.ArtistSearchRow
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.db.dao.SongMetadataRow
import kotlinx.coroutines.flow.Flow

data class SongLyricPreview(
    val sourceUri: String,
    val preview: String
)

interface SongSearchRepository {
    fun searchSongs(
        query: String,
        type: LocalSearchType
    ): Flow<List<SongListRow>>

    fun searchSongsForLocalSearch(query: String): Flow<List<SongMetadataRow>>

    fun searchLyricsForLocalSearch(query: String): Flow<List<LocalLyricSearchResult>>

    suspend fun rebuildMissingLyricSearchTextIndex()

    fun searchAlbumsForLocalSearch(query: String): Flow<List<AlbumSearchRow>>

    fun searchArtistsForLocalSearch(query: String): Flow<List<ArtistSearchRow>>

    fun observeSongsByAlbumForSearch(
        album: String,
        albumArtist: String?
    ): Flow<List<SongListRow>>

    fun observeSongsByArtistForSearch(artist: String): Flow<List<SongListRow>>

    fun observeAlbumsByArtistForSearch(artist: String): Flow<List<AlbumSearchRow>>

    suspend fun getDistinctLyricPreviews(uris: List<String>): List<SongLyricPreview>
}
