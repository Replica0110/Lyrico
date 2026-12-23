package com.lonx.lyrico.data.db

import android.app.Application
import androidx.room.Room
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import com.lonx.lyrico.data.db.entity.FolderEntity
import com.lonx.lyrico.data.db.entity.SongEntity
import com.lonx.lyrico.data.db.entity.SongLyricsEntity
import com.lonx.lyrico.data.song.search.LyricFtsIndexer
import com.lonx.lyrico.data.song.search.SongSearchRepositoryImpl
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [35], application = Application::class)
class SplitSongLyricsMigrationTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val name = "lyrics-migration-test.db"

    @Test
    fun upgradePreservesSongsLyricsAndReferences() = runBlocking {
        val lyrics = "[00:01.00]原文🎵\r\n".repeat(4_000)
        createV23 { db ->
            db.execSQL("INSERT INTO folders VALUES (1, '/music', NULL, 5, 0, 1, 0, 0)")
            db.execSQL("INSERT INTO artists VALUES (1, 'Artist', 'artist', 'A', 'A', 1, 1, 'song7', 5, 6)")
            db.execSQL("INSERT INTO albums VALUES (1, 'Album', NULL, 'album', 'A', 'A', 1, 'song7', 5, '2025', 6)")
            fun insert(id: Int, text: String?, index: String?) {
                db.execSQL(
                    """
                    INSERT INTO songs (id, folderId, mediaId, filePath, fileName, uri, lyrics, lyricSearchText,
                        durationMilliseconds, bitrate, sampleRate, channels, fileLastModified, dbUpdateTime,
                        titleGroupKey, titleSortKey, artistGroupKey, artistSortKey, rating, comment)
                    VALUES (?, 1, 99, '/music/a', 'a', ?, ?, ?, 1000, 320, 44100, 2, 5, 6, 'T', 'T', 'A', 'A', 4, '备注')
                    """.trimIndent(),
                    arrayOf<Any?>(id, "song$id", text, index)
                )
            }
            insert(7, lyrics, "原文")
            insert(8, "", "")
            insert(9, null, null)
            insert(10, "未索引", null)
            insert(11, null, "保留索引")
            insert(99, null, null)
            db.execSQL("DELETE FROM songs WHERE id = 99")
            db.execSQL("INSERT INTO artist_song VALUES (1, 7)")
            db.execSQL("INSERT INTO album_song VALUES (1, 7)")
            db.execSQL("INSERT INTO song_custom_tag_keys VALUES ('song7', 'CUSTOM')")
            db.execSQL("INSERT INTO song_lyric_lines_fts VALUES ('song7', 0, '原文', 'validation')")
        }

        val database = Room.databaseBuilder(context, LyricoDatabase::class.java, name)
            .addMigrations(LyricoDatabase.MIGRATION_23_24)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = database.songDao()
            val db = database.openHelper.writableDatabase
            val song = requireNotNull(dao.getSongByUri("song7"))
            assertEquals(7L, song.id)
            assertEquals("备注", song.comment)
            assertEquals(4, song.rating)
            assertEquals(lyrics, dao.getLyrics("song7"))
            assertEquals("", dao.getLyrics("song8"))
            assertNull(dao.getLyrics("song9"))
            assertEquals("未索引", dao.getLyrics("song10"))
            assertEquals(listOf(10L), dao.pendingLyricIds())
            assertEquals(listOf(true, true, false, true, false), dao.getSongsWithTags()
                .sortedBy { it.song.id }.map { it.hasLyrics })
            assertTrue(db.query("PRAGMA foreign_key_check").use { !it.moveToFirst() })
            assertTrue(db.query("SELECT 1 FROM song_lyrics WHERE songId=11 AND lyricSearchText='保留索引'").use { it.moveToFirst() })
            assertTrue(db.query("SELECT 1 FROM song_lyric_lines_fts WHERE indexedText MATCH 'validation'").use { it.moveToFirst() })
            val related = listOf("artist_song", "album_song", "song_custom_tag_keys", "song_lyric_lines_fts")
            related.forEach { table -> assertTrue(db.query("SELECT 1 FROM $table").use { it.moveToFirst() }) }

            val added = SongEntity(folderId = 1, mediaId = 1, uri = "new", filePath = "/b", fileName = "b")
            assertEquals(listOf(-1L, 100L), dao.upsertAll(listOf(song.copy(title = "变更"), added)))
            assertEquals(lyrics, dao.getLyrics("song7"))
            dao.deleteByUri("song7")
            assertFalse(db.query("SELECT 1 FROM song_lyrics WHERE songId = 7").use { it.moveToFirst() })
            related.forEach { table -> assertFalse(db.query("SELECT 1 FROM $table").use { it.moveToFirst() }) }
        } finally {
            database.close()
        }
    }

    @Test
    fun freshLibraryKeepsLyricsAcrossIndexRebuildAndRenameUntilCleared() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(context, LyricoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            LyricoDatabase.configureLibraryIndexes(database.openHelper.writableDatabase)
            val dao = database.songDao()
            val folder = database.folderDao().insert(FolderEntity(path = "/music"))
            val song = SongEntity(folderId = folder, mediaId = 1, uri = "old", filePath = "/a", fileName = "a")
            val id = dao.upsertAll(listOf(song)).single()
            val text = "[00:01.00]validation"
            val row = SongLyricsEntity(id, text, null)
            database.withTransaction {
                dao.saveRawLyrics(listOf(row))
            }
            assertEquals(text, dao.getLyrics("old"))
            assertEquals(0, dao.getLyricFtsRowCount())

            val search = SongSearchRepositoryImpl(database)
            LyricFtsIndexer.indexPending(database) { _, _ -> }
            assertEquals("old", search.searchLyricsForLocalSearch("validation").first().single().song.uri)
            database.withTransaction {
                assertEquals(1, dao.renameSong(id, "old", "new", "/b", "b", "B", "B", 5))
                dao.updateLyricFtsUri("old", "new")
            }
            assertNull(dao.getLyrics("old"))
            assertEquals(text, dao.getLyrics("new"))
            assertEquals("new", search.searchLyricsForLocalSearch("validation").first().single().song.uri)

            database.withTransaction {
                dao.saveRawLyrics(listOf(row.copy(lyrics = null)))
            }
            assertTrue(search.searchLyricsForLocalSearch("validation").first().isEmpty())
            LyricFtsIndexer.indexPending(database) { _, _ -> }
            assertNull(dao.getLyrics("new"))
            assertFalse(dao.getSongsWithTags().single().hasLyrics)
            assertEquals(0, dao.getLyricFtsRowCount())
        } finally {
            database.close()
        }
    }

    private fun createV23(populate: (SupportSQLiteDatabase) -> Unit) {
        val callback = object : SupportSQLiteOpenHelper.Callback(23) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                val schema = File("schemas/com.lonx.lyrico.data.db.LyricoDatabase/23.json")
                val entities = JSONObject(schema.readText()).getJSONObject("database").getJSONArray("entities")
                for (i in 0 until entities.length()) {
                    val entity = entities.getJSONObject(i)
                    val table = entity.getString("tableName")
                    fun create(item: JSONObject) {
                        db.execSQL(item.getString("createSql").replace("\${TABLE_NAME}", table))
                    }
                    create(entity)
                    val indices = entity.optJSONArray("indices") ?: continue
                    for (j in 0 until indices.length()) create(indices.getJSONObject(j))
                }
                LyricoDatabase.configureLibraryIndexes(db)
                populate(db)
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = error("Unexpected upgrade")
        }
        val config = SupportSQLiteOpenHelper.Configuration.builder(context).name(name).callback(callback).build()
        FrameworkSQLiteOpenHelperFactory().create(config).use { it.writableDatabase }
    }
}
