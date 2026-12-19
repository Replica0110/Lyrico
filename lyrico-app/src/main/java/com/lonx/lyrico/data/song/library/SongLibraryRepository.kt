package com.lonx.lyrico.data.song.library

import com.lonx.audiotag.model.AudioTagData
import com.lonx.lyrico.data.db.dao.SongFileRow
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.db.dao.SongMetadataRow
import com.lonx.lyrico.data.db.entity.SongEntity
import com.lonx.lyrico.data.song.file.RenameSongFileResult
import kotlinx.coroutines.flow.Flow

/** 列表不包含歌词正文和搜索索引。需要完整标签时按 URI 读取单曲。 */
interface SongLibraryRepository {
    fun observeSongs(
        sortBy: SongSortBy,
        order: SortOrder,
        folderId: Long? = null
    ): Flow<List<SongListRow>>

    suspend fun getSongByUri(uri: String): SongEntity?

    suspend fun getSongsByUris(uris: List<String>): List<SongListRow>

    fun observeSongsWithTags(): Flow<List<SongMetadataRow>>

    suspend fun getSongsWithTags(uris: List<String>): List<SongMetadataRow>

    suspend fun getBatchTaskSongs(uris: List<String>): List<SongFileRow>

    suspend fun getLyrics(uri: String): String?

    suspend fun getSongUrisWithLyrics(
        uris: List<String>,
        matches: (String) -> Boolean
    ): Set<String>

    suspend fun getSongsByAlbum(album: String, artist: String): List<SongListRow>

    suspend fun getSongCount(): Int

    /** Synchronize a saved file snapshot and its indexes; external files need not be in the library. */
    suspend fun synchronizeSavedTags(uri: String, tagData: AudioTagData): SongEntity?

    suspend fun synchronizeRenamedSong(songId: Long, result: RenameSongFileResult.Success)

    suspend fun deleteSongsByUris(uris: List<String>)
}
