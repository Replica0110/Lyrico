package com.lonx.lyrico.data.song.library

import com.lonx.lyrico.data.db.dao.ArtistCoverCandidateRow
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.db.entity.AlbumEntity
import com.lonx.lyrico.data.db.entity.ArtistEntity
import kotlinx.coroutines.flow.Flow

interface LibraryIndexRepository {
    fun observeArtists(): Flow<List<ArtistEntity>>
    fun observeArtistById(artistId: Long): Flow<ArtistEntity?>
    fun observeArtistCoverCandidates(): Flow<List<ArtistCoverCandidateRow>>
    fun observeArtistCoverCandidatesByAlbumId(albumId: Long): Flow<List<ArtistCoverCandidateRow>>
    fun observeSongsByArtistId(artistId: Long): Flow<List<SongListRow>>
    fun observeAlbumsByArtistId(artistId: Long): Flow<List<AlbumEntity>>
    fun observeAlbums(): Flow<List<AlbumEntity>>
    fun observeAlbumById(albumId: Long): Flow<AlbumEntity?>
    fun observeArtistsByAlbumId(albumId: Long): Flow<List<ArtistEntity>>
    fun observeSongsByAlbumId(albumId: Long): Flow<List<SongListRow>>
    suspend fun getSongsByAlbumId(albumId: Long): List<SongListRow>
    fun searchArtists(query: String): Flow<List<ArtistEntity>>
    fun searchAlbums(query: String): Flow<List<AlbumEntity>>
    suspend fun rebuildAllIndexes()
    suspend fun rebuildArtistIndex()
    suspend fun rebuildAlbumIndex()
    /** 在调用方写入歌曲的事务中，刷新这一批歌曲涉及的艺术家和专辑。 */
    suspend fun reindexSongsInTransaction(uris: List<String>, pruneOrphans: Boolean = true)
    suspend fun pruneOrphansInTransaction()
    suspend fun refreshAndPruneIndexes()
    suspend fun ensureIndexesCurrent()
}
