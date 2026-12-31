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
import com.lonx.lyrico.domain.artist.trimTagName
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

    override fun observeArtistCoverCandidatesByAlbumId(albumId: Long) =
        database.observeLibraryList("songs", "folders", "artist_song", "album_song") {
            indexDao.getArtistCoverCandidatesByAlbumId(albumId)
        }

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

    override fun observeArtistsByAlbumId(albumId: Long): Flow<List<ArtistEntity>> {
        return database.observeLibraryList("artists", "artist_song", "album_song", "songs", "folders") {
            indexDao.getArtistsByAlbumId(albumId)
        }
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

            forEachIndexBatch { songs ->
                indexArtists(songs, artistConfig)
                indexAlbums(songs)
            }

            refreshAndPruneIndexesInTransaction()
        }
        settingsRepository.markArtistIndexRebuilt(artistConfig)
    }

    override suspend fun rebuildArtistIndex() {
        val artistConfig = settingsRepository.artistSplitConfigFlow.first()

        database.withTransaction {
            indexDao.clearArtistRefs()
            indexDao.clearArtists()

            forEachIndexBatch { songs ->
                indexArtists(songs, artistConfig)
            }

            indexDao.refreshArtistStats()
            indexDao.refreshArtistCovers()
            indexDao.deleteOrphanArtists()
        }
        settingsRepository.markArtistIndexRebuilt(artistConfig)
    }

    override suspend fun rebuildAlbumIndex() {
        database.withTransaction {
            indexDao.clearAlbumRefs()
            indexDao.clearAlbums()

            forEachIndexBatch { songs ->
                indexAlbums(songs)
            }

            indexDao.refreshAlbumStats()
            indexDao.refreshAlbumCovers()
            indexDao.deleteOrphanAlbums()
            indexDao.refreshArtistStats()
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
        if (artistIds.isNotEmpty()) indexDao.deleteArtistRefsBySongIds(songIds)
        if (albumIds.isNotEmpty()) indexDao.deleteAlbumRefsBySongIds(songIds)
        artistIds.addAll(indexArtists(songs, config))
        albumIds.addAll(indexAlbums(songs))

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
        if (savedVersion < LIBRARY_INDEX_VERSION) {
            rebuildAllIndexes()
            settingsRepository.saveLibraryIndexVersion(LIBRARY_INDEX_VERSION)
        } else if (settingsRepository.artistIndexRebuildPending.first()) {
            rebuildArtistIndex()
        }
    }

    private suspend fun forEachIndexBatch(action: suspend (List<LibraryIndexSong>) -> Unit) {
        var offset = 0
        while (true) {
            val songs = songDao.getLibraryIndexSongs(INDEX_REBUILD_BATCH_SIZE, offset)
            if (songs.isEmpty()) break

            action(songs)
            offset += songs.size
        }
    }

    // 一批内每个分组只计算一次排序键。插入时保留已有分组，统一回查 ID 后批量保存关联。
    private suspend fun indexArtists(songs: List<LibraryIndexSong>, config: ArtistSplitConfig): Collection<Long> {
        val artists = linkedMapOf<String, ArtistEntity>()
        val refs = mutableListOf<Pair<String, Long>>()
        for (song in songs) {
            for (name in ArtistNameSplitter.splitArtists(song.artist, config)) {
                val key = name.normalizedArtistKey()
                artists.getOrPut(key) {
                    val sort = SortKeyUtils.getSortKeys(name)
                    ArtistEntity(name = name, normalizedName = key, groupKey = sort.groupKey, sortKey = sort.sortKey)
                }
                refs.add(key to song.id)
            }
        }
        if (artists.isEmpty()) return emptyList()
        indexDao.insertArtists(artists.values.toList())
        val ids = artists.keys.chunked(INDEX_REBUILD_BATCH_SIZE)
            .flatMap { indexDao.getArtistsByNames(it) }
            .associate { it.normalizedKey to it.id }
        indexDao.insertArtistSongRefs(refs.map { (key, songId) -> ArtistSongCrossRef(ids.getValue(key), songId) })
        return ids.values
    }

    private suspend fun indexAlbums(songs: List<LibraryIndexSong>): Collection<Long> {
        val albums = linkedMapOf<String, AlbumEntity>()
        val refs = mutableListOf<Pair<String, Long>>()
        for (song in songs) {
            val name = song.album?.trimTagName().orEmpty()
            if (name.isEmpty()) continue
            val artist = song.albumArtist?.trimTagName()?.takeIf { it.isNotEmpty() }
            val key = normalizedAlbumKey(name, artist)
            albums.getOrPut(key) {
                val sort = SortKeyUtils.getSortKeys(name)
                AlbumEntity(
                    name = name, albumArtist = artist, normalizedKey = key,
                    groupKey = sort.groupKey, sortKey = sort.sortKey
                )
            }
            refs.add(key to song.id)
        }
        if (albums.isEmpty()) return emptyList()
        indexDao.insertAlbums(albums.values.toList())
        val ids = albums.keys.chunked(INDEX_REBUILD_BATCH_SIZE)
            .flatMap { indexDao.getAlbumsByKeys(it) }
            .associate { it.normalizedKey to it.id }
        indexDao.insertAlbumSongRefs(refs.map { (key, songId) -> AlbumSongCrossRef(ids.getValue(key), songId) })
        return ids.values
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
        const val LIBRARY_INDEX_VERSION = 5
        const val INDEX_REBUILD_BATCH_SIZE = 500
    }
}
