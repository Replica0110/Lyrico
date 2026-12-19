package com.lonx.lyrico.data.song.library

import androidx.room.withTransaction
import com.lonx.lyrico.data.db.LyricoDatabase
import com.lonx.lyrico.data.db.dao.LibraryIndexDao
import com.lonx.lyrico.data.db.dao.LibraryIndexSong
import com.lonx.lyrico.data.db.dao.SongDao
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.db.entity.AlbumEntity
import com.lonx.lyrico.data.db.entity.AlbumSongCrossRef
import com.lonx.lyrico.data.db.entity.ArtistEntity
import com.lonx.lyrico.data.db.entity.ArtistSongCrossRef
import com.lonx.lyrico.data.settings.ArtistSplitConfig
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.song.mapper.SortKeyUtils
import com.lonx.lyrico.domain.artist.ArtistNameSplitter
import com.lonx.lyrico.domain.artist.normalizedArtistKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class LibraryIndexRepositoryImpl(
    private val database: LyricoDatabase,
    private val songDao: SongDao,
    private val indexDao: LibraryIndexDao,
    private val settingsRepository: SettingsRepository
) : LibraryIndexRepository {

    override fun observeArtists(): Flow<List<ArtistEntity>> {
        return database.observeLibraryList("artists") { indexDao.getArtists() }
    }

    override fun observeArtistById(artistId: Long): Flow<ArtistEntity?> {
        return indexDao.observeArtistById(artistId)
    }

    override fun observeArtistCoverCandidates() =
        database.observeLibraryList("songs", "folders", "artist_song") { indexDao.getArtistCoverCandidates() }

    override fun observeSongsByArtistId(artistId: Long): Flow<List<SongListRow>> {
        return database.observeLibraryList("songs", "folders", "artist_song") { indexDao.getSongsByArtistId(artistId) }
    }

    override fun observeAlbumsByArtistId(artistId: Long): Flow<List<AlbumEntity>> {
        return database.observeLibraryList("albums", "album_song", "artist_song", "songs", "folders") {
            indexDao.getAlbumsByArtistId(artistId)
        }
    }

    override fun observeAlbums(): Flow<List<AlbumEntity>> {
        return database.observeLibraryList("albums") { indexDao.getAlbums() }
    }

    override fun observeAlbumById(albumId: Long): Flow<AlbumEntity?> {
        return indexDao.observeAlbumById(albumId)
    }

    override fun observeSongsByAlbumId(albumId: Long): Flow<List<SongListRow>> {
        return database.observeLibraryList("songs", "folders", "album_song") { indexDao.getSongsByAlbumId(albumId) }
    }

    override suspend fun getSongsByAlbumId(albumId: Long): List<SongListRow> {
        return indexDao.getSongsByAlbumId(albumId)
    }

    override fun searchArtists(query: String): Flow<List<ArtistEntity>> {
        return database.observeLibraryList("artists") { indexDao.searchArtists(query) }
    }

    override fun searchAlbums(query: String): Flow<List<AlbumEntity>> {
        return database.observeLibraryList("albums") { indexDao.searchAlbums(query) }
    }

    override suspend fun rebuildAllIndexes() {
        val artistConfig = settingsRepository.artistSplitConfigFlow.first()

        database.withTransaction {
            indexDao.clearArtistRefs()
            indexDao.clearArtists()
            indexDao.clearAlbumRefs()
            indexDao.clearAlbums()

            forEachLibraryIndexSong { song ->
                indexArtistsForSong(song, artistConfig)
                indexAlbumForSong(song)
            }

            refreshAndPruneIndexesInTransaction()
        }
    }

    override suspend fun rebuildArtistIndex() {
        val artistConfig = settingsRepository.artistSplitConfigFlow.first()

        database.withTransaction {
            indexDao.clearArtistRefs()
            indexDao.clearArtists()

            forEachLibraryIndexSong { song ->
                indexArtistsForSong(song, artistConfig)
            }

            indexDao.refreshArtistStats()
            indexDao.refreshArtistCovers()
            indexDao.deleteOrphanArtists()
        }
    }

    override suspend fun rebuildAlbumIndex() {
        database.withTransaction {
            indexDao.clearAlbumRefs()
            indexDao.clearAlbums()

            forEachLibraryIndexSong { song ->
                indexAlbumForSong(song)
            }

            indexDao.refreshAlbumStats()
            indexDao.refreshAlbumCovers()
            indexDao.deleteOrphanAlbums()
        }
    }

    override suspend fun reindexSongsInTransaction(uris: List<String>, pruneOrphans: Boolean) {
        if (uris.isEmpty()) return
        val config = settingsRepository.artistSplitConfigFlow.first()
        val songs = songDao.getLibraryIndexSongsByUris(uris)
        if (songs.isEmpty()) return

        // 改名或改标签可能改变归属，旧分组也要更新统计并清除空项。
        val songIds = songs.map { it.id }
        val artistIds = indexDao.getArtistIds(songIds).toMutableSet()
        val albumIds = indexDao.getAlbumIds(songIds).toMutableSet()
        songs.forEach { song ->
            indexDao.deleteArtistRefsBySongId(song.id)
            indexDao.deleteAlbumRefsBySongId(song.id)
            indexArtistsForSong(song, config)
            indexAlbumForSong(song)
        }
        artistIds.addAll(indexDao.getArtistIds(songIds))
        albumIds.addAll(indexDao.getAlbumIds(songIds))

        artistIds.chunked(INDEX_REBUILD_BATCH_SIZE).forEach { ids ->
            indexDao.refreshArtistStats(ids)
            indexDao.refreshArtistCovers(ids)
            if (pruneOrphans) indexDao.deleteOrphanArtists(ids)
        }
        albumIds.chunked(INDEX_REBUILD_BATCH_SIZE).forEach { ids ->
            indexDao.refreshAlbumStats(ids)
            indexDao.refreshAlbumCovers(ids)
            if (pruneOrphans) indexDao.deleteOrphanAlbums(ids)
        }
    }

    override suspend fun refreshAndPruneIndexes() {
        database.withTransaction {
            refreshAndPruneIndexesInTransaction()
        }
    }

    override suspend fun ensureIndexesCurrent() {
        val savedVersion = settingsRepository.getLibraryIndexVersion()
        if (savedVersion >= LIBRARY_INDEX_VERSION) return

        rebuildAllIndexes()
        settingsRepository.saveLibraryIndexVersion(LIBRARY_INDEX_VERSION)
    }

    private suspend fun forEachLibraryIndexSong(action: suspend (LibraryIndexSong) -> Unit) {
        var offset = 0
        while (true) {
            val songs = songDao.getLibraryIndexSongs(INDEX_REBUILD_BATCH_SIZE, offset)
            if (songs.isEmpty()) break

            songs.forEach { song -> action(song) }
            offset += songs.size
        }
    }

    private suspend fun indexArtistsForSong(
        song: LibraryIndexSong,
        config: ArtistSplitConfig
    ) {
        val artists = ArtistNameSplitter.splitArtists(song.artist, config)

        for (artistName in artists) {
            val normalizedName = artistName.normalizedArtistKey()
            val sortKeys = SortKeyUtils.getSortKeys(artistName)

            val insertedId = indexDao.insertArtist(
                ArtistEntity(
                    name = artistName,
                    normalizedName = normalizedName,
                    groupKey = sortKeys.groupKey,
                    sortKey = sortKeys.sortKey
                )
            )

            val artistId = if (insertedId > 0) {
                insertedId
            } else {
                indexDao.getArtistIdByNormalizedName(normalizedName) ?: continue
            }

            indexDao.insertArtistSongRef(
                ArtistSongCrossRef(
                    artistId = artistId,
                    songId = song.id
                )
            )
        }
    }

    private suspend fun indexAlbumForSong(song: LibraryIndexSong) {
        val albumName = song.album?.trim().orEmpty()
        if (albumName.isBlank()) return

        val albumArtist = song.albumArtist
            ?.trim()
            ?.takeIf { it.isNotBlank() }

        val normalizedKey = normalizedAlbumKey(albumName, albumArtist)
        val sortKeys = SortKeyUtils.getSortKeys(albumName)

        val insertedId = indexDao.insertAlbum(
            AlbumEntity(
                name = albumName,
                albumArtist = albumArtist,
                normalizedKey = normalizedKey,
                groupKey = sortKeys.groupKey,
                sortKey = sortKeys.sortKey
            )
        )

        val albumId = if (insertedId > 0) {
            insertedId
        } else {
            indexDao.getAlbumIdByNormalizedKey(normalizedKey) ?: return
        }

        indexDao.insertAlbumSongRef(
            AlbumSongCrossRef(
                albumId = albumId,
                songId = song.id
            )
        )
    }

    private suspend fun refreshAndPruneIndexesInTransaction() {
        indexDao.refreshArtistStats()
        indexDao.refreshAlbumStats()
        indexDao.refreshArtistCovers()
        indexDao.refreshAlbumCovers()
        pruneOrphansInTransaction()
    }

    override suspend fun pruneOrphansInTransaction() {
        indexDao.deleteOrphanArtists()
        indexDao.deleteOrphanAlbums()
    }

    private companion object {
        const val LIBRARY_INDEX_VERSION = 4
        const val INDEX_REBUILD_BATCH_SIZE = 500
    }
}
