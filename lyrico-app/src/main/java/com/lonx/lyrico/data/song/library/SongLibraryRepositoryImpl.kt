package com.lonx.lyrico.data.song.library

import androidx.room.withTransaction
import com.lonx.audiotag.model.AudioTagData
import com.lonx.lyrico.data.db.LyricoDatabase
import com.lonx.lyrico.data.db.dao.SongDao
import com.lonx.lyrico.data.db.dao.SongFileRow
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.db.dao.SongLyricsForFts
import com.lonx.lyrico.data.db.dao.SongMetadataRow
import com.lonx.lyrico.data.db.entity.SongEntity
import com.lonx.lyrico.data.editfield.CustomTagKeyRepository
import com.lonx.lyrico.data.song.file.RenameSongFileResult
import com.lonx.lyrico.data.song.mapper.SongMetadataMapper
import com.lonx.lyrico.data.song.mapper.SortKeyUpdater
import com.lonx.lyrico.data.song.search.LyricFtsIndexer
import com.lonx.lyrico.domain.lyrics.LyricsSearchTextExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.withContext

class SongLibraryRepositoryImpl(
    private val database: LyricoDatabase,
    private val customTagKeyRepository: CustomTagKeyRepository,
    private val libraryIndexRepository: LibraryIndexRepository,
    private val songMetadataMapper: SongMetadataMapper,
    private val sortKeyUpdater: SortKeyUpdater,
) : SongLibraryRepository {
    private val songDao: SongDao = database.songDao()

    override fun observeSongs(
        sortBy: SongSortBy,
        order: SortOrder,
        folderId: Long?
    ): Flow<List<SongListRow>> {
        val query = SongQueryBuilder.build(SongSortInfo(sortBy, order), folderId)
        return database.observeLibraryList("songs", "folders") { songDao.getSongs(query) }
    }

    override suspend fun getSongByUri(uri: String): SongEntity? {
        return withContext(Dispatchers.IO) {
            songDao.getSongByUri(uri)
        }
    }

    override fun observeSongsWithTags(): Flow<List<SongMetadataRow>> =
        database.observeLibraryList("songs", "folders", "song_lyrics") { songDao.getSongsWithTags() }

    override suspend fun getSongsByUris(uris: List<String>): List<SongListRow> =
        loadInSelectionOrder(uris, songDao::getSongsByUris) { it.uri }

    override suspend fun getSongsWithTags(uris: List<String>): List<SongMetadataRow> =
        loadInSelectionOrder(uris, songDao::getSongsWithTags) { it.song.uri }

    override suspend fun getBatchTaskSongs(uris: List<String>): List<SongFileRow> =
        loadInSelectionOrder(uris, songDao::getBatchTaskSongs) { it.uri }

    private suspend fun <T> loadInSelectionOrder(
        uris: List<String>,
        query: suspend (List<String>) -> List<T>,
        uri: (T) -> String
    ): List<T> = withContext(Dispatchers.IO) {
        // IN 不保证返回顺序，任务和预览都按用户的选择顺序排列。
        uris.chunked(URI_BATCH_SIZE).flatMap { chunk ->
            val byUri = query(chunk).associateBy(uri)
            chunk.mapNotNull(byUri::get)
        }
    }

    override suspend fun getLyrics(uri: String): String? = songDao.getLyrics(uri)

    override suspend fun getSongUrisWithLyrics(
        uris: List<String>,
        matches: (String) -> Boolean
    ): Set<String> = withContext(Dispatchers.IO) {
        buildSet {
            uris.chunked(LYRICS_BATCH_SIZE).forEach { chunk ->
                songDao.getSongLyricsByUris(chunk).forEach { row ->
                    if (matches(row.lyrics)) add(row.uri)
                }
            }
        }
    }

    override suspend fun getSongsByAlbum(album: String, artist: String): List<SongListRow> {
        return withContext(Dispatchers.IO) {
            songDao.getSongsByAlbum(album, artist)
        }
    }

    override suspend fun getSongCount(): Int {
        return withContext(Dispatchers.IO) {
            songDao.getSongCount()
        }
    }

    override suspend fun synchronizeSavedTags(uri: String, tagData: AudioTagData): SongEntity? =
        withContext(Dispatchers.IO) {
            database.withTransaction {
                val song = songDao.getSongByUri(uri) ?: return@withTransaction null
                val updated = songMetadataMapper.applyAudioTagData(song, tagData)
                songDao.update(updated)
                val lyrics = SongLyricsForFts(
                    updated.id, uri, tagData.lyrics, LyricsSearchTextExtractor.toSearchText(tagData.lyrics)
                )
                LyricFtsIndexer.saveSongLyrics(songDao, listOf(lyrics), indexLyrics = true)
                customTagKeyRepository.replaceForSong(uri, tagData.customFields)
                libraryIndexRepository.reindexSongsInTransaction(listOf(updated.uri))
                updated
            }
        }

    override suspend fun synchronizeRenamedSong(songId: Long, result: RenameSongFileResult.Success) {
        withContext(Dispatchers.IO) {
            database.withTransaction {
                // 重命名不改标签。仅当标题为空时，文件名会影响标题排序。
                val title = songDao.getTitle(result.oldUri)
                val keys = sortKeyUpdater.titleKeys(title, result.newFileName)
                val affected = songDao.renameSong(
                    id = songId,
                    oldUri = result.oldUri,
                    newUri = result.newUri,
                    filePath = result.newFilePath,
                    fileName = result.newFileName,
                    groupKey = keys.groupKey,
                    sortKey = keys.sortKey,
                    now = System.currentTimeMillis()
                )
                check(affected == 1) { "Song changed before rename could be synchronized" }
                if (result.oldUri != result.newUri) {
                    songDao.updateLyricFtsUri(result.oldUri, result.newUri)
                    customTagKeyRepository.updateSongUri(result.oldUri, result.newUri)
                }
                libraryIndexRepository.reindexSongsInTransaction(listOf(result.newUri))
            }
        }
    }

    override suspend fun deleteSongsByUris(uris: List<String>) {
        withContext(Dispatchers.IO) {
            if (uris.isNotEmpty()) {
                database.withTransaction {
                    uris.chunked(50).forEach { chunk ->
                        songDao.deleteByUris(chunk)
                    }
                    database.folderDao().performPostScanCleanup()
                    libraryIndexRepository.refreshAndPruneIndexes()
                }
            }
        }
    }

    private companion object {
        const val URI_BATCH_SIZE = 500
        const val LYRICS_BATCH_SIZE = 50
    }
}

// 先合并 Room 的变更通知再查库。首屏立即读取，连续写入期间保留最后一次刷新。
internal fun <T> LyricoDatabase.observeLibraryList(
    vararg tables: String,
    query: suspend () -> List<T>
): Flow<List<T>> = invalidationTracker.createFlow(*tables)
    .conflate()
    .transform {
        emit(query())
        delay(LIBRARY_REFRESH_INTERVAL_MS)
    }
    .distinctUntilChanged()
    .conflate()
    .flowOn(Dispatchers.IO)

private const val LIBRARY_REFRESH_INTERVAL_MS = 250L
