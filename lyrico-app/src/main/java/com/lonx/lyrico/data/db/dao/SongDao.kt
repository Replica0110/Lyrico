package com.lonx.lyrico.data.db.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.SkipQueryVerification
import androidx.room.Update
import androidx.room.Upsert
import androidx.sqlite.db.SupportSQLiteQuery
import com.lonx.lyrico.data.db.entity.SongEntity
import com.lonx.lyrico.data.db.entity.SongLyricsEntity

data class SongSyncInfo(
    val id: Long,
    val uri: String,
    val filePath: String,
    val fileLastModified: Long,
    val fileSize: Long,
    val durationMilliseconds: Int,
    val folderId: Long,
    val source: String
)

data class LibraryIndexSong(
    val id: Long,
    val artist: String?,
    val albumArtist: String?,
    val album: String?
)

data class SongLyrics(
    val id: Long,
    val uri: String,
    val lyrics: String
)

data class SongLyricsForFts(
    val id: Long,
    val uri: String,
    val lyrics: String?,
    val lyricSearchText: String?
)

data class LocalLyricSearchRow(
    val matchedLine: String,
    @Embedded val song: SongListRow
)

data class AlbumSearchRow(
    val album: String,
    val albumArtist: String?,
    val songCount: Int,
    val coverSongUri: String?,
    val coverSongLastModified: Long
)

data class ArtistSearchRow(
    val artist: String,
    val songCount: Int,
    val albumCount: Int,
    val coverSongUri: String?,
    val coverSongLastModified: Long
)

@Dao
interface SongDao {

    // ================= 写入操作 =================

    @Upsert
    suspend fun upsertAll(songs: List<SongEntity>): List<Long>

    @Upsert
    suspend fun upsertLyrics(rows: List<SongLyricsEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(song: SongEntity)

    @Update
    suspend fun update(song: SongEntity)

    @Query("""
        UPDATE songs SET uri = :newUri, filePath = :filePath, fileName = :fileName,
            titleGroupKey = :groupKey, titleSortKey = :sortKey,
            fileLastModified = :now, dbUpdateTime = :now
        WHERE id = :id AND uri = :oldUri
    """)
    suspend fun renameSong(
        id: Long,
        oldUri: String,
        newUri: String,
        filePath: String,
        fileName: String,
        groupKey: String,
        sortKey: String,
        now: Long
    ): Int

    @SkipQueryVerification
    @Query("UPDATE song_lyric_lines_fts SET songUri = :newUri WHERE songUri = :oldUri")
    suspend fun updateLyricFtsUri(oldUri: String, newUri: String)

    // ================= 删除操作 =================

    /**
     * 批量删除指定 URI 的歌曲 (推荐使用)
     */
    @Query("DELETE FROM songs WHERE uri IN (:uris)")
    suspend fun deleteByUris(uris: List<String>)

    /**
     * 根据 URI 删除单条 (可选，但在 Repository deleteSong 中很有用)
     */
    @Query("DELETE FROM songs WHERE uri = :uri")
    suspend fun deleteByUri(uri: String)

    @Query("DELETE FROM songs")
    suspend fun clear()

    // ================= 查询操作 (单条) =================

    /**
     * 根据 URI 查询 (主要查询方式)
     */
    @Query("SELECT * FROM songs WHERE uri = :uri LIMIT 1")
    suspend fun getSongByUri(uri: String): SongEntity?

    @Query("SELECT $SONG_LIST_COLUMNS FROM songs AS s WHERE s.uri IN (:uris)")
    suspend fun getSongsByUris(uris: List<String>): List<SongListRow>

    @Query("SELECT mediaId, uri, filePath, fileName FROM songs WHERE uri IN (:uris)")
    suspend fun getBatchTaskSongs(uris: List<String>): List<SongFileRow>

    @Query("SELECT $SONG_TAG_COLUMNS FROM songs AS s WHERE s.uri IN (:uris)")
    suspend fun getSongsWithTags(uris: List<String>): List<SongMetadataRow>

    @Query("""
        SELECT $SONG_TAG_COLUMNS FROM songs AS s
        INNER JOIN folders AS f ON s.folderId = f.id
        WHERE f.isIgnored = 0
        ORDER BY s.titleSortKey ASC
    """)
    suspend fun getSongsWithTags(): List<SongMetadataRow>

    @Query("SELECT title FROM songs WHERE uri = :uri LIMIT 1")
    suspend fun getTitle(uri: String): String?

    @Query("SELECT lyrics FROM song_lyrics WHERE songId = (SELECT id FROM songs WHERE uri = :uri)")
    suspend fun getLyrics(uri: String): String?

    @Query("""
        SELECT s.id, s.uri, l.lyrics FROM songs AS s
        JOIN song_lyrics AS l ON l.songId = s.id
        WHERE s.uri IN (:uris) AND l.lyrics IS NOT NULL
    """)
    suspend fun getSongLyricsByUris(uris: List<String>): List<SongLyrics>

    // ================= 查询操作 (同步与元数据) =================
    /**
     * 获取同步所需信息；SELECT 的列名必须与 [SongSyncInfo] 的字段名一致。
     */
    @Query("SELECT id, uri, filePath, fileLastModified, fileSize, durationMilliseconds, folderId, source FROM songs")
    suspend fun getAllSyncInfo(): List<SongSyncInfo>

    /**
     * 获取未忽略歌曲的总数
     */
    @Query("""
        SELECT COUNT(*) FROM songs AS s
        INNER JOIN folders AS f ON s.folderId = f.id
        WHERE f.isIgnored = 0
    """)
    suspend fun getSongCount(): Int

    // ================= 查询操作 (列表与排序) =================

    /**
     * 全字段搜索
     */
    @Query("""
        SELECT $SONG_LIST_COLUMNS FROM songs AS s
        INNER JOIN folders AS f ON s.folderId = f.id
        WHERE f.isIgnored = 0 AND (
            (:searchType = 'ALL' AND (
                s.title LIKE '%' || :query || '%' 
                OR s.artist LIKE '%' || :query || '%'
                OR s.album LIKE '%' || :query || '%'
                OR s.fileName LIKE '%' || :query || '%'
            ))
            OR (:searchType = 'TITLE' AND s.title LIKE '%' || :query || '%')
            OR (:searchType = 'ARTIST' AND s.artist LIKE '%' || :query || '%')
            OR (:searchType = 'ALBUM' AND s.album LIKE '%' || :query || '%')
            OR (:searchType = 'FILE_NAME' AND s.fileName LIKE '%' || :query || '%')
        )
        ORDER BY 
            CASE 
                WHEN :searchType = 'ALL' THEN
                    CASE 
                        WHEN s.title LIKE :query || '%' THEN 1
                        WHEN s.title LIKE '%' || :query || '%' THEN 2
                        WHEN s.artist LIKE '%' || :query || '%' THEN 3
                        WHEN s.album LIKE '%' || :query || '%' THEN 4
                        ELSE 5 
                    END
                WHEN :searchType = 'TITLE' THEN CASE WHEN s.title LIKE :query || '%' THEN 1 ELSE 2 END
                WHEN :searchType = 'ARTIST' THEN CASE WHEN s.artist LIKE :query || '%' THEN 1 ELSE 2 END
                WHEN :searchType = 'ALBUM' THEN CASE WHEN s.album LIKE :query || '%' THEN 1 ELSE 2 END
                WHEN :searchType = 'FILE_NAME' THEN CASE WHEN s.fileName LIKE :query || '%' THEN 1 ELSE 2 END
                ELSE 1
            END,
            s.title ASC
    """)
    suspend fun searchSongsByType(query: String, searchType: String): List<SongListRow>

    @Query("""
        SELECT $SONG_TAG_COLUMNS FROM songs AS s
        INNER JOIN folders AS f ON s.folderId = f.id
        WHERE f.isIgnored = 0
          AND (
              s.title LIKE '%' || :query || '%'
              OR s.artist LIKE '%' || :query || '%'
              OR s.albumArtist LIKE '%' || :query || '%'
              OR s.album LIKE '%' || :query || '%'
              OR s.date LIKE '%' || :query || '%'
              OR s.language LIKE '%' || :query || '%'
              OR s.genre LIKE '%' || :query || '%'
              OR s.lyricist LIKE '%' || :query || '%'
              OR s.composer LIKE '%' || :query || '%'
              OR s.copyright LIKE '%' || :query || '%'
              OR s.comment LIKE '%' || :query || '%'
          )
        ORDER BY
            CASE
                WHEN s.title LIKE :query || '%' THEN 0
                WHEN s.artist LIKE :query || '%' THEN 1
                WHEN s.albumArtist LIKE :query || '%' THEN 2
                WHEN s.album LIKE :query || '%' THEN 3
                ELSE 4
            END,
            s.title ASC,
            s.fileName ASC
    """)
    suspend fun searchSongsForLocalSearch(query: String): List<SongMetadataRow>

    @Query("""
        SELECT s.id, s.uri, l.lyrics FROM song_lyrics AS l
        JOIN songs AS s ON s.id = l.songId
        WHERE l.songId > :lastId AND l.lyrics IS NOT NULL
          AND TRIM(l.lyrics) != ''
          AND (l.lyricSearchText IS NULL OR l.lyricSearchText = l.lyrics)
        ORDER BY l.songId
        LIMIT :limit
    """)
    suspend fun getSongsNeedingLyricSearchTextIndex(lastId: Long, limit: Int): List<SongLyrics>

    @Query("""
        SELECT s.id, s.uri, l.lyrics, l.lyricSearchText FROM songs AS s
        JOIN song_lyrics AS l ON l.songId = s.id
        WHERE s.uri IN (:uris)
          AND l.lyrics IS NOT NULL AND TRIM(l.lyrics) != ''
          AND l.lyricSearchText IS NULL
    """)
    suspend fun getSongLyricsMissingIndex(uris: List<String>): List<SongLyricsForFts>

    @Query("UPDATE song_lyrics SET lyricSearchText = :lyricSearchText WHERE songId = :songId")
    suspend fun updateLyricSearchText(
        songId: Long,
        lyricSearchText: String?
    )

    @SkipQueryVerification
    @Query("SELECT COUNT(*) FROM song_lyric_lines_fts")
    suspend fun getLyricFtsRowCount(): Int

    @SkipQueryVerification
    @Query("DELETE FROM song_lyric_lines_fts")
    suspend fun clearLyricFts()

    @SkipQueryVerification
    @Query("DELETE FROM song_lyric_lines_fts WHERE songUri IN (:uris)")
    suspend fun deleteLyricFtsByUris(uris: List<String>)

    @SkipQueryVerification
    @Query(
        """
        INSERT INTO song_lyric_lines_fts(songUri, lineIndex, lineText, indexedText)
        VALUES(:songUri, :lineIndex, :lineText, :indexedText)
        """
    )
    suspend fun insertLyricFtsLine(
        songUri: String,
        lineIndex: Int,
        lineText: String,
        indexedText: String
    )

    @Query("""
        SELECT s.id, s.uri, l.lyrics, l.lyricSearchText FROM song_lyrics AS l
        JOIN songs AS s ON s.id = l.songId
        WHERE l.songId > :lastId
          AND l.lyrics IS NOT NULL
          AND TRIM(l.lyrics) != ''
        ORDER BY l.songId ASC
        LIMIT :limit
    """)
    suspend fun getSongLyricsForFtsAfterId(
        lastId: Long,
        limit: Int
    ): List<SongLyricsForFts>

    @RawQuery
    suspend fun searchLyricFtsForLocalSearch(
        query: SupportSQLiteQuery
    ): List<LocalLyricSearchRow>

    @Query("""
        SELECT
            album,
            albumArtist,
            COUNT(*) AS songCount,
            coverSongUri,
            coverSongLastModified
        FROM (
            SELECT
                TRIM(s.album) AS album,
                COALESCE(
                    NULLIF(TRIM(s.albumArtist), ''),
                    NULLIF(TRIM(s.artist), '')
                ) AS albumArtist,
                s.uri AS coverSongUri,
                s.fileLastModified AS coverSongLastModified
            FROM songs AS s
            INNER JOIN folders AS f ON s.folderId = f.id
            WHERE f.isIgnored = 0
              AND s.album IS NOT NULL
              AND TRIM(s.album) != ''
              AND s.album LIKE '%' || :query || '%'
            ORDER BY
                CASE WHEN s.album LIKE :query || '%' THEN 0 ELSE 1 END,
                s.album ASC,
                COALESCE(s.discNumber, 0) ASC,
                CAST(NULLIF(s.trackerNumber, '') AS INTEGER) ASC,
                s.title ASC,
                s.fileName ASC
        )
        GROUP BY album, albumArtist
        ORDER BY
            CASE WHEN album LIKE :query || '%' THEN 0 ELSE 1 END,
            album ASC
    """)
    suspend fun searchAlbumsForLocalSearch(query: String): List<AlbumSearchRow>

    @Query("""
        SELECT
            artist,
            COUNT(*) AS songCount,
            COUNT(DISTINCT NULLIF(album, '')) AS albumCount,
            coverSongUri,
            coverSongLastModified
        FROM (
            SELECT
                TRIM(s.artist) AS artist,
                TRIM(s.album) AS album,
                s.uri AS coverSongUri,
                s.fileLastModified AS coverSongLastModified
            FROM songs AS s
            INNER JOIN folders AS f ON s.folderId = f.id
            WHERE f.isIgnored = 0
              AND s.artist IS NOT NULL
              AND TRIM(s.artist) != ''
              AND s.artist LIKE '%' || :query || '%'
            ORDER BY
                CASE WHEN s.artist LIKE :query || '%' THEN 0 ELSE 1 END,
                s.artist ASC,
                s.album ASC,
                COALESCE(s.discNumber, 0) ASC,
                CAST(NULLIF(s.trackerNumber, '') AS INTEGER) ASC,
                s.title ASC,
                s.fileName ASC
        )
        GROUP BY artist
        ORDER BY
            CASE WHEN artist LIKE :query || '%' THEN 0 ELSE 1 END,
            artist ASC
    """)
    suspend fun searchArtistsForLocalSearch(query: String): List<ArtistSearchRow>

    @Query("""
        SELECT $SONG_LIST_COLUMNS FROM songs AS s
        INNER JOIN folders AS f ON s.folderId = f.id
        WHERE f.isIgnored = 0
          AND TRIM(s.album) = :album
          AND (
              :albumArtist IS NULL
              OR TRIM(s.albumArtist) = :albumArtist
              OR TRIM(s.artist) = :albumArtist
          )
        ORDER BY
            COALESCE(s.discNumber, 0) ASC,
            CAST(NULLIF(s.trackerNumber, '') AS INTEGER) ASC,
            s.title ASC,
            s.fileName ASC
    """)
    suspend fun getSongsByAlbumForSearch(
        album: String,
        albumArtist: String?
    ): List<SongListRow>

    @Query("""
        SELECT $SONG_LIST_COLUMNS FROM songs AS s
        INNER JOIN folders AS f ON s.folderId = f.id
        WHERE f.isIgnored = 0
          AND TRIM(s.artist) = :artist
        ORDER BY
            s.album ASC,
            COALESCE(s.discNumber, 0) ASC,
            CAST(NULLIF(s.trackerNumber, '') AS INTEGER) ASC,
            s.title ASC,
            s.fileName ASC
    """)
    suspend fun getSongsByArtistForSearch(artist: String): List<SongListRow>

    @Query("""
        SELECT
            album,
            albumArtist,
            COUNT(*) AS songCount,
            coverSongUri,
            coverSongLastModified
        FROM (
            SELECT
                TRIM(s.album) AS album,
                COALESCE(
                    NULLIF(TRIM(s.albumArtist), ''),
                    NULLIF(TRIM(s.artist), '')
                ) AS albumArtist,
                s.uri AS coverSongUri,
                s.fileLastModified AS coverSongLastModified
            FROM songs AS s
            INNER JOIN folders AS f ON s.folderId = f.id
            WHERE f.isIgnored = 0
              AND TRIM(s.artist) = :artist
              AND s.album IS NOT NULL
              AND TRIM(s.album) != ''
            ORDER BY
                s.album ASC,
                COALESCE(s.discNumber, 0) ASC,
                CAST(NULLIF(s.trackerNumber, '') AS INTEGER) ASC,
                s.title ASC,
                s.fileName ASC
        )
        GROUP BY album, albumArtist
        ORDER BY album ASC
    """)
    suspend fun getAlbumsByArtistForSearch(artist: String): List<AlbumSearchRow>

    @Query("SELECT id, artist, albumArtist, album FROM songs WHERE uri IN (:uris)")
    suspend fun getLibraryIndexSongsByUris(uris: List<String>): List<LibraryIndexSong>

    @Query("""
        SELECT id, artist, albumArtist, album
        FROM songs
        ORDER BY id ASC
        LIMIT :limit OFFSET :offset
    """)
    suspend fun getLibraryIndexSongs(limit: Int, offset: Int): List<LibraryIndexSong>

    @RawQuery
    suspend fun getSongs(query: SupportSQLiteQuery): List<SongListRow>

    /**
     * 获取专辑下的歌曲；同专辑且同艺术家的歌曲排在最前。
     */
    @Query("""
        SELECT $SONG_LIST_COLUMNS FROM songs AS s
        INNER JOIN folders AS f ON s.folderId = f.id
        WHERE f.isIgnored = 0 AND s.album = :album
        ORDER BY CASE WHEN s.artist = :artist THEN 0 ELSE 1 END, s.trackerNumber ASC
    """)
    suspend fun getSongsByAlbum(album: String, artist: String): List<SongListRow>
}
