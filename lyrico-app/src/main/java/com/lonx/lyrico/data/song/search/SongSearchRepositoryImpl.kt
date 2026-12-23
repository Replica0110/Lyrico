package com.lonx.lyrico.data.song.search

import androidx.sqlite.db.SimpleSQLiteQuery
import com.lonx.lyrico.data.db.LyricoDatabase
import com.lonx.lyrico.data.db.dao.AlbumSearchRow
import com.lonx.lyrico.data.db.dao.ArtistSearchRow
import com.lonx.lyrico.data.db.dao.SONG_LIST_COLUMNS
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.db.dao.SongMetadataRow
import com.lonx.lyrico.data.song.library.observeLibraryList
import com.lonx.lyrico.domain.lyrics.LyricsColumnSorter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class SongSearchRepositoryImpl(
    private val database: LyricoDatabase
) : SongSearchRepository {
    private val songDao = database.songDao()

    override fun searchSongs(query: String, type: LocalSearchType): Flow<List<SongListRow>> {
        return database.observeLibraryList("songs", "folders") { songDao.searchSongsByType(query, type.value) }
    }

    override fun searchSongsForLocalSearch(query: String): Flow<List<SongMetadataRow>> {
        // 原文变更与歌曲更新同事务提交。后台仅写搜索索引时不重复查询所有标签。
        return database.observeLibraryList("songs", "folders") {
            songDao.searchSongsForLocalSearch(query)
        }
    }

    override fun searchLyricsForLocalSearch(query: String): Flow<List<LocalLyricSearchResult>> {
        val ftsQuery = LyricFtsIndexer.buildQuery(query) ?: return kotlinx.coroutines.flow.flowOf(emptyList())
        val sql = SimpleSQLiteQuery(
            """
            SELECT
                fts.lineText AS matchedLine,
                $SONG_LIST_COLUMNS
            FROM (
                SELECT
                    songUri,
                    MIN(CAST(lineIndex AS INTEGER)) AS firstMatchIndex
                FROM song_lyric_lines_fts
                WHERE song_lyric_lines_fts MATCH ?
                GROUP BY songUri
            ) AS best
            INNER JOIN song_lyric_lines_fts AS fts
                ON fts.songUri = best.songUri
                AND CAST(fts.lineIndex AS INTEGER) = best.firstMatchIndex
            INNER JOIN songs AS s ON s.uri = fts.songUri
            INNER JOIN song_lyrics AS l ON l.songId = s.id AND l.lyricSearchText <> ''
            INNER JOIN folders AS f ON s.folderId = f.id
            WHERE f.isIgnored = 0
            ORDER BY s.title ASC, s.fileName ASC, fts.lineIndex ASC
            LIMIT ?
            """.trimIndent(),
            arrayOf<Any>(ftsQuery, LOCAL_LYRIC_SEARCH_LIMIT)
        )
        return database.observeLibraryList("songs", "folders", "song_lyrics") {
            songDao.searchLyricFtsForLocalSearch(sql).map { row ->
                LocalLyricSearchResult(song = row.song, lyricLine = row.matchedLine)
            }
        }
    }

    override fun searchAlbumsForLocalSearch(query: String): Flow<List<AlbumSearchRow>> {
        return database.observeLibraryList("songs", "folders") { songDao.searchAlbumsForLocalSearch(query) }
    }

    override fun searchArtistsForLocalSearch(query: String): Flow<List<ArtistSearchRow>> {
        return database.observeLibraryList("songs", "folders") { songDao.searchArtistsForLocalSearch(query) }
    }

    override fun observeSongsByAlbumForSearch(
        album: String,
        albumArtist: String?
    ): Flow<List<SongListRow>> {
        return database.observeLibraryList("songs", "folders") { songDao.getSongsByAlbumForSearch(album, albumArtist) }
    }

    override fun observeSongsByArtistForSearch(artist: String): Flow<List<SongListRow>> {
        return database.observeLibraryList("songs", "folders") { songDao.getSongsByArtistForSearch(artist) }
    }

    override fun observeAlbumsByArtistForSearch(artist: String): Flow<List<AlbumSearchRow>> {
        return database.observeLibraryList("songs", "folders") { songDao.getAlbumsByArtistForSearch(artist) }
    }

    override suspend fun getDistinctLyricPreviews(
        uris: List<String>
    ): List<SongLyricPreview> = withContext(Dispatchers.IO) {
        // 避免 SQLite 为整批歌词正文建临时排序表。按选择顺序只保留摘要、短预览和原曲 URI。
        val seen = mutableSetOf<String>()
        buildList {
            for (chunk in uris.chunked(LYRIC_PREVIEW_BATCH_SIZE)) {
                val songs = songDao.getSongLyricsByUris(chunk).associateBy { it.uri }
                for (uri in chunk) {
                    val lyrics = songs[uri]?.lyrics?.trim(' ') ?: continue
                    if (lyrics.isEmpty() || !seen.add(LyricsColumnSorter.fingerprint(lyrics))) continue
                    add(SongLyricPreview(uri, lyrics.take(256)))
                }
            }
        }
    }

    private companion object {
        const val LYRIC_PREVIEW_BATCH_SIZE = 16
        const val LOCAL_LYRIC_SEARCH_LIMIT = 500
    }
}
