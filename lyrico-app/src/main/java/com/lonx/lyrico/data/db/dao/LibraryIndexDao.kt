package com.lonx.lyrico.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.lonx.lyrico.data.db.entity.AlbumEntity
import com.lonx.lyrico.data.db.entity.AlbumSongCrossRef
import com.lonx.lyrico.data.db.entity.ArtistEntity
import com.lonx.lyrico.data.db.entity.ArtistSongCrossRef
import kotlinx.coroutines.flow.Flow

data class ArtistCoverCandidateRow(
    val artistId: Long,
    val uri: String,
    val lastModified: Long
)

data class LibraryGroupId(val id: Long, val normalizedKey: String)

@Dao
interface LibraryIndexDao {
    @Query("DELETE FROM artist_song WHERE songId IN (:songIds)")
    suspend fun deleteArtistRefsBySongIds(songIds: List<Long>)

    @Query("DELETE FROM album_song WHERE songId IN (:songIds)")
    suspend fun deleteAlbumRefsBySongIds(songIds: List<Long>)

    @Query("DELETE FROM artist_song")
    suspend fun clearArtistRefs()

    @Query("DELETE FROM artists")
    suspend fun clearArtists()

    @Query("DELETE FROM album_song")
    suspend fun clearAlbumRefs()

    @Query("DELETE FROM albums")
    suspend fun clearAlbums()

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertArtists(artists: List<ArtistEntity>)

    @Query("SELECT id, normalizedName AS normalizedKey FROM artists WHERE normalizedName IN (:names)")
    suspend fun getArtistsByNames(names: List<String>): List<LibraryGroupId>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArtistSongRefs(refs: List<ArtistSongCrossRef>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAlbums(albums: List<AlbumEntity>)

    @Query("SELECT id, normalizedKey FROM albums WHERE normalizedKey IN (:keys)")
    suspend fun getAlbumsByKeys(keys: List<String>): List<LibraryGroupId>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlbumSongRefs(refs: List<AlbumSongCrossRef>)

    @Query(REFRESH_ARTIST_STATS)
    suspend fun refreshArtistStats(updatedAt: Long = System.currentTimeMillis())

    @Query(REFRESH_ARTIST_STATS + " WHERE id IN (:ids)")
    suspend fun refreshArtistStats(ids: List<Long>, updatedAt: Long = System.currentTimeMillis())

    @Query(REFRESH_ALBUM_STATS)
    suspend fun refreshAlbumStats(updatedAt: Long = System.currentTimeMillis())

    @Query(REFRESH_ALBUM_STATS + " WHERE id IN (:ids)")
    suspend fun refreshAlbumStats(ids: List<Long>, updatedAt: Long = System.currentTimeMillis())

    @Query(REFRESH_ARTIST_COVERS)
    suspend fun refreshArtistCovers()

    @Query(REFRESH_ARTIST_COVERS + " WHERE id IN (:ids)")
    suspend fun refreshArtistCovers(ids: List<Long>)

    @Query(REFRESH_ALBUM_COVERS)
    suspend fun refreshAlbumCovers()

    @Query(REFRESH_ALBUM_COVERS + " WHERE id IN (:ids)")
    suspend fun refreshAlbumCovers(ids: List<Long>)

    @Query("DELETE FROM artists WHERE id NOT IN (SELECT DISTINCT artistId FROM artist_song)")
    suspend fun deleteOrphanArtists()

    @Query("""
        DELETE FROM artists WHERE id IN (:ids)
        AND NOT EXISTS (SELECT 1 FROM artist_song WHERE artistId = artists.id)
    """)
    suspend fun deleteOrphanArtists(ids: List<Long>)

    @Query("SELECT DISTINCT artistId FROM artist_song WHERE songId IN (:songIds)")
    suspend fun getArtistIds(songIds: List<Long>): List<Long>

    @Query("DELETE FROM albums WHERE id NOT IN (SELECT DISTINCT albumId FROM album_song)")
    suspend fun deleteOrphanAlbums()

    @Query("""
        DELETE FROM albums WHERE id IN (:ids)
        AND NOT EXISTS (SELECT 1 FROM album_song WHERE albumId = albums.id)
    """)
    suspend fun deleteOrphanAlbums(ids: List<Long>)

    @Query("SELECT DISTINCT albumId FROM album_song WHERE songId IN (:songIds)")
    suspend fun getAlbumIds(songIds: List<Long>): List<Long>

    @Query("""
        SELECT *
        FROM artists
        WHERE songCount > 0
        ORDER BY sortKey ASC, name ASC
    """)
    suspend fun getArtists(): List<ArtistEntity>

    @Query("""
        SELECT *
        FROM artists
        WHERE id = :artistId
        LIMIT 1
    """)
    fun observeArtistById(artistId: Long): Flow<ArtistEntity?>

    @Query("$ARTIST_COVER_CANDIDATES ORDER BY ars.artistId ASC, $ARTIST_SONG_ORDER")
    suspend fun getArtistCoverCandidates(): List<ArtistCoverCandidateRow>

    // 专辑只限定参与艺术家，海报可能嵌在这些艺术家的其他专辑中。
    @Query("""
        $ARTIST_COVER_CANDIDATES
          AND ars.artistId IN ($ALBUM_ARTIST_IDS)
        ORDER BY ars.artistId ASC, $ARTIST_SONG_ORDER
    """)
    suspend fun getArtistCoverCandidatesByAlbumId(albumId: Long): List<ArtistCoverCandidateRow>

    @Query("""
        SELECT $SONG_LIST_COLUMNS
        FROM songs AS s
        INNER JOIN artist_song AS ars ON s.id = ars.songId
        INNER JOIN folders AS f ON s.folderId = f.id
        WHERE ars.artistId = :artistId
          AND f.isIgnored = 0
        ORDER BY $ARTIST_SONG_ORDER
    """)
    suspend fun getSongsByArtistId(artistId: Long): List<SongListRow>

    @Query("""
        SELECT DISTINCT a.*
        FROM albums AS a
        INNER JOIN album_song AS als ON a.id = als.albumId
        INNER JOIN artist_song AS ars ON als.songId = ars.songId
        INNER JOIN songs AS s ON s.id = als.songId
        INNER JOIN folders AS f ON f.id = s.folderId
        WHERE ars.artistId = :artistId
          AND f.isIgnored = 0
        ORDER BY a.sortKey ASC, a.name ASC
    """)
    suspend fun getAlbumsByArtistId(artistId: Long): List<AlbumEntity>

    @Query("""
        SELECT * FROM albums
        WHERE songCount > 0
        ORDER BY sortKey ASC, name ASC
    """)
    suspend fun getAlbums(): List<AlbumEntity>

    @Query("""
        SELECT * FROM artists
        WHERE id IN ($ALBUM_ARTIST_IDS)
        ORDER BY sortKey ASC, name ASC
    """)
    suspend fun getArtistsByAlbumId(albumId: Long): List<ArtistEntity>

    @Query("SELECT * FROM albums WHERE id = :albumId LIMIT 1")
    fun observeAlbumById(albumId: Long): Flow<AlbumEntity?>

    @Query("""
        SELECT $SONG_LIST_COLUMNS
        FROM songs AS s
        INNER JOIN album_song AS als ON s.id = als.songId
        INNER JOIN folders AS f ON s.folderId = f.id
        WHERE als.albumId = :albumId
          AND f.isIgnored = 0
        ORDER BY COALESCE(s.discNumber, 0) ASC,
            CAST(NULLIF(s.trackerNumber, '') AS INTEGER) ASC,
            s.titleSortKey ASC, s.fileName ASC
    """)
    suspend fun getSongsByAlbumId(albumId: Long): List<SongListRow>

    @Query("""
        SELECT id, name, normalizedName, groupKey, sortKey, songCount, albumCount, coverSongUri, coverSongLastModified, updatedAt
        FROM artists
        WHERE name LIKE '%' || :query || '%'
          AND songCount > 0
        ORDER BY CASE WHEN name LIKE :query || '%' THEN 0 ELSE 1 END,
            sortKey ASC, name ASC
    """)
    suspend fun searchArtists(query: String): List<ArtistEntity>

    @Query("""
        SELECT *
        FROM albums
        WHERE name LIKE '%' || :query || '%'
          AND songCount > 0
        ORDER BY CASE WHEN name LIKE :query || '%' THEN 0 ELSE 1 END,
            sortKey ASC, name ASC
    """)
    suspend fun searchAlbums(query: String): List<AlbumEntity>
}

private const val ALBUM_ARTIST_IDS = """
    SELECT ars.artistId
    FROM album_song AS als
    INNER JOIN artist_song AS ars ON ars.songId = als.songId
    INNER JOIN songs AS s ON s.id = als.songId
    INNER JOIN folders AS f ON f.id = s.folderId
    WHERE als.albumId = :albumId AND f.isIgnored = 0
"""

// 按候选歌曲的目录 ID 检查可见性，避免专辑查询从所有非忽略目录遍历曲库。
private const val ARTIST_COVER_CANDIDATES = """
    SELECT ars.artistId AS artistId, s.uri AS uri, s.fileLastModified AS lastModified
    FROM artist_song AS ars
    INNER JOIN songs AS s ON s.id = ars.songId
    WHERE EXISTS (SELECT 1 FROM folders AS f WHERE f.id = s.folderId AND f.isIgnored = 0)
"""

private const val ARTIST_SONG_ORDER = """
    s.album ASC, COALESCE(s.discNumber, 0) ASC,
    CAST(NULLIF(s.trackerNumber, '') AS INTEGER) ASC,
    s.titleSortKey ASC, s.fileName ASC
"""

private const val REFRESH_ARTIST_STATS = """
    UPDATE artists
    SET
        songCount = (
            SELECT COUNT(*)
            FROM artist_song AS ars
            INNER JOIN songs AS s ON s.id = ars.songId
            INNER JOIN folders AS f ON f.id = s.folderId
            WHERE ars.artistId = artists.id
              AND f.isIgnored = 0
        ),
        albumCount = (
            SELECT COUNT(DISTINCT als.albumId)
            FROM artist_song AS ars
            INNER JOIN album_song AS als ON als.songId = ars.songId
            INNER JOIN songs AS s ON s.id = ars.songId
            INNER JOIN folders AS f ON f.id = s.folderId
            WHERE ars.artistId = artists.id
              AND f.isIgnored = 0
        ),
        updatedAt = :updatedAt
"""

private const val REFRESH_ARTIST_COVERS = """
    UPDATE artists
    SET
        coverSongUri = (
            SELECT s.uri
            FROM artist_song AS ars
            INNER JOIN songs AS s ON s.id = ars.songId
            INNER JOIN folders AS f ON f.id = s.folderId
            WHERE ars.artistId = artists.id
              AND f.isIgnored = 0
            ORDER BY $ARTIST_SONG_ORDER
            LIMIT 1
        ),
        coverSongLastModified = COALESCE((
            SELECT s.fileLastModified
            FROM artist_song AS ars
            INNER JOIN songs AS s ON s.id = ars.songId
            INNER JOIN folders AS f ON f.id = s.folderId
            WHERE ars.artistId = artists.id
              AND f.isIgnored = 0
            ORDER BY $ARTIST_SONG_ORDER
            LIMIT 1
        ), 0)
"""

private const val REFRESH_ALBUM_STATS = """
    UPDATE albums
    SET
        songCount = (
            SELECT COUNT(*)
            FROM album_song AS als
            INNER JOIN songs AS s ON s.id = als.songId
            INNER JOIN folders AS f ON f.id = s.folderId
            WHERE als.albumId = albums.id
              AND f.isIgnored = 0
        ),
        updatedAt = :updatedAt
"""

private const val REFRESH_ALBUM_COVERS = """
    UPDATE albums
    SET
        coverSongUri = (
            SELECT s.uri
            FROM album_song AS als
            INNER JOIN songs AS s ON s.id = als.songId
            INNER JOIN folders AS f ON f.id = s.folderId
            WHERE als.albumId = albums.id
              AND f.isIgnored = 0
            ORDER BY COALESCE(s.discNumber, 0) ASC,
                CAST(NULLIF(s.trackerNumber, '') AS INTEGER) ASC,
                s.titleSortKey ASC, s.fileName ASC
            LIMIT 1
        ),
        coverSongLastModified = COALESCE((
            SELECT s.fileLastModified
            FROM album_song AS als
            INNER JOIN songs AS s ON s.id = als.songId
            INNER JOIN folders AS f ON f.id = s.folderId
            WHERE als.albumId = albums.id
              AND f.isIgnored = 0
            ORDER BY COALESCE(s.discNumber, 0) ASC,
                CAST(NULLIF(s.trackerNumber, '') AS INTEGER) ASC,
                s.titleSortKey ASC, s.fileName ASC
            LIMIT 1
        ), 0),
        year = (
            SELECT TRIM(s.date)
            FROM album_song AS als
            INNER JOIN songs AS s ON s.id = als.songId
            INNER JOIN folders AS f ON f.id = s.folderId
            WHERE als.albumId = albums.id
              AND f.isIgnored = 0
              AND TRIM(COALESCE(s.date, '')) != ''
            ORDER BY COALESCE(s.discNumber, 0) ASC,
                CAST(NULLIF(s.trackerNumber, '') AS INTEGER) ASC,
                s.titleSortKey ASC,
                s.fileName ASC
            LIMIT 1
        )
"""
