package com.lonx.lyrico.data.song.search

import android.app.Application
import androidx.room.Room
import androidx.room.RoomDatabase
import com.lonx.lyrico.data.db.LyricoDatabase
import com.lonx.lyrico.data.db.entity.FolderEntity
import com.lonx.lyrico.data.db.entity.SongEntity
import com.lonx.lyrico.data.db.entity.SongLyricsEntity
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.song.scan.LibraryScanManager
import com.lonx.lyrico.data.song.scan.LibraryScanState
import java.lang.reflect.Proxy
import java.util.concurrent.Executor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [35], application = Application::class)
class LyricIndexManagerTest {
    private val enabled = MutableStateFlow(true)
    private val scans = MutableStateFlow(LibraryScanState(isScanning = true))

    @Test
    fun pausedScanThenToggleAndEditWithoutRescan() = runBlocking {
        val database = newLibrary()
        val dao = database.songDao()
        val manager = LyricIndexManager(database, stub<SettingsRepository>("getLyricIndexEnabled", enabled),
            stub<LibraryScanManager>("getState", scans))
        val search = SongSearchRepositoryImpl(database)
        val job = launch(Dispatchers.IO) { manager.run() }
        try {
            withTimeout(15_000) {
                manager.state.first { it == LyricIndexState.Paused }
                val folder = database.folderDao().insert(FolderEntity(path = "/music"))
                val id = dao.upsertAll(listOf(song(folder, 1))).single()
                val row = SongLyricsEntity(id, "[00:01.00]原文\n[00:02.00]原文", null)
                dao.saveRawLyrics(listOf(row))
                assertEquals(1, dao.pendingLyricIds().size)
                assertEquals(0, dao.getLyricFtsRowCount())
                scans.value = LibraryScanState()
                val match = search.searchLyricsForLocalSearch("原文").first { it.isNotEmpty() }
                assertEquals("原文", match.single().lyricLine)
                assertEquals(1, dao.getLyricFtsRowCount())

                scans.value = LibraryScanState(queuedScanCount = 1)
                manager.state.first { it == LyricIndexState.Paused }
                enabled.value = false
                manager.state.first { it == LyricIndexState.Idle }
                scans.value = LibraryScanState()
                dao.saveRawLyrics(listOf(row))
                assertEquals(0, dao.pendingLyricIds().size)
                dao.saveRawLyrics(listOf(row.copy(lyrics = "[00:03.00]Validation")))
                assertEquals(1, dao.pendingLyricIds().size)
                assertTrue(search.searchLyricsForLocalSearch("原文").first().isEmpty())
                enabled.value = true
                assertEquals("Validation", search.searchLyricsForLocalSearch("valid").first { it.isNotEmpty() }.single().lyricLine)
                assertEquals(1, dao.getLyricFtsRowCount())

                dao.saveRawLyrics(listOf(row.copy(lyrics = "[00:01.00]编辑后")))
                search.searchLyricsForLocalSearch("编辑").first { it.isNotEmpty() }
                assertTrue(search.searchLyricsForLocalSearch("valid").first().isEmpty())
                assertEquals(0, dao.pendingLyricIds().size)
            }
        } finally {
            job.cancelAndJoin()
            database.close()
        }
    }

    @Test
    fun restoresMissingLegacyRowsInEmptyAndPartiallyIndexedLibraries() = runBlocking {
        for (partial in listOf(false, true)) checkLegacyIndex(partial)
    }

    private suspend fun checkLegacyIndex(partial: Boolean) = kotlinx.coroutines.coroutineScope {
        val database = newLibrary()
        try {
            val dao = database.songDao()
            val folder = database.folderDao().insert(FolderEntity(path = "/music"))
            val ids = dao.upsertAll(listOf(song(folder, 1), song(folder, 2)))
            dao.insertLyrics(listOf(
                SongLyricsEntity(ids[0], "[00:01.00]迁移歌词", "迁移歌词"),
                SongLyricsEntity(ids[1], "无可搜索内容", "")
            ))
            if (partial) {
                val indexed = dao.upsertAll(listOf(song(folder, 3))).single()
                dao.saveRawLyrics(listOf(SongLyricsEntity(indexed, "[00:03.00]已有歌词", null)))
                LyricFtsIndexer.indexPending(database) { _, _ -> }
                assertEquals(1, dao.getLyricFtsRowCount())
            }
            assertEquals(0, dao.pendingLyricIds().size)
            val manager = LyricIndexManager(database, stub<SettingsRepository>("getLyricIndexEnabled", enabled),
                stub<LibraryScanManager>("getState", scans))
            scans.value = LibraryScanState()
            val job = launch(Dispatchers.IO) { manager.run() }
            try {
                withTimeout(10_000) {
                    val search = SongSearchRepositoryImpl(database)
                    search.searchLyricsForLocalSearch("迁移").first { it.size == 1 }
                    assertTrue(search.searchLyricsForLocalSearch("内容").first().isEmpty())
                    if (partial) assertEquals("3", search.searchLyricsForLocalSearch("已有").first().single().song.uri)
                    assertEquals(if (partial) 2 else 1, dao.getLyricFtsRowCount())
                }
            } finally {
                job.cancelAndJoin()
            }
        } finally {
            database.close()
        }
    }

    @Test
    fun legacyTtmlIsReindexedOnceAndResumesAfterDatabaseReopen() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val name = "legacy-ttml-index.db"
        var checks = 0
        fun openDatabase() = Room.databaseBuilder(context, LyricoDatabase::class.java, name)
            .allowMainThreadQueries()
            .setQueryCallback({ sql, _ ->
                if (sql.contains("UPDATE song_lyrics") && sql.contains("song_lyric_lines_fts")) checks++
            }, Executor { it.run() })
            .build().also { LyricoDatabase.configureLibraryIndexes(it.openHelper.writableDatabase) }

        val raw = """<tt:tt xmlns:tt="http://www.w3.org/ns/ttml"><tt:body><tt:div>""" +
            """<tt:p begin="1s" end="2s">hello</tt:p><tt:p begin="3s" end="4s">world</tt:p>""" +
            """</tt:div></tt:body></tt:tt>"""
        val original = openDatabase()
        try {
            val dao = original.songDao()
            val folder = original.folderDao().insert(FolderEntity(path = "/music"))
            val ids = dao.upsertAll(listOf(song(folder, 1), song(folder, 2)))
            dao.insertLyrics(listOf(
                SongLyricsEntity(ids[0], raw, "helloworld"),
                SongLyricsEntity(ids[1], "[00:01.00]existing", "existing")
            ))
            val db = original.openHelper.writableDatabase
            db.execSQL("INSERT INTO song_lyric_lines_fts VALUES ('1', 0, 'helloworld', 'helloworld')")
            db.execSQL("INSERT INTO song_lyric_lines_fts VALUES ('2', 0, 'existing', 'existing')")
            val search = SongSearchRepositoryImpl(original)
            assertTrue(search.searchLyricsForLocalSearch("world").first().isEmpty())
            dao.migrateLyricIndex()
            assertEquals(listOf(ids[0]), dao.pendingLyricIds())
            assertTrue(search.searchLyricsForLocalSearch("helloworld").first().isEmpty())
            assertEquals("2", search.searchLyricsForLocalSearch("existing").first().single().song.uri)
        } finally {
            original.close()
        }

        // 模拟迁移标记提交后进程退出。重启应继续待办，不再检查整张 FTS。
        val resumed = openDatabase()
        try {
            resumed.songDao().migrateLyricIndex()
            LyricFtsIndexer.indexPending(resumed) { _, total -> assertEquals(1, total) }
            val search = SongSearchRepositoryImpl(resumed)
            assertEquals("1", search.searchLyricsForLocalSearch("world").first().single().song.uri)
            assertTrue(search.searchLyricsForLocalSearch("helloworld").first().isEmpty())
            assertEquals(3, resumed.songDao().getLyricFtsRowCount())
            assertEquals(raw, resumed.songDao().getLyrics("1"))
        } finally {
            resumed.close()
        }

        val complete = openDatabase()
        try {
            val dao = complete.songDao()
            dao.migrateLyricIndex()
            val song = requireNotNull(dao.getSongByUri("1"))
            dao.update(song.copy(title = "Updated"))
            dao.saveRawLyrics(listOf(SongLyricsEntity(song.id, raw, null)))
            assertTrue(dao.pendingLyricIds().isEmpty())
            assertEquals(1, checks)
        } finally {
            complete.close()
            context.deleteDatabase(name)
        }
    }

    @Test
    fun interruptedIndexResumesMissingRowsAndRejectsStaleResults() = runBlocking {
        val database = newLibrary()
        try {
            val dao = database.songDao()
            val folder = database.folderDao().insert(FolderEntity(path = "/music"))
            val ids = dao.upsertAll((1..65).map { song(folder, it) })
            val rows = ids.map { SongLyricsEntity(it, "[00:01.00]原文", null) }
            dao.saveRawLyrics(rows)
            val stale = dao.getPendingLyrics(ids.take(3))
            dao.saveRawLyrics(listOf(rows[0].copy(lyrics = "新版")))
            val renamed = stale[1]
            dao.renameSong(renamed.id, renamed.uri, "new", "/new", "new", "N", "N", 5)
            dao.deleteByUri(stale[2].uri)
            stale.forEach { row ->
                assertEquals(0, dao.publishLyricSearchText(row.id, row.uri, row.lyrics, "过期"))
            }
            val interrupted = runCatching {
                LyricFtsIndexer.indexPending(database) { current, _ ->
                    if (current > 0) throw InterruptedException()
                }
            }
            assertTrue(interrupted.exceptionOrNull() is InterruptedException)
            val remaining = dao.pendingLyricIds().size
            assertTrue(remaining in 1..63)
            LyricFtsIndexer.indexPending(database) { _, total -> assertEquals(remaining, total) }
            assertEquals(0, dao.pendingLyricIds().size)
            assertEquals(64, dao.getLyricFtsRowCount())
            val search = SongSearchRepositoryImpl(database)
            assertEquals(63, search.searchLyricsForLocalSearch("原文").first().size)
            assertEquals("1", search.searchLyricsForLocalSearch("新版").first().single().song.uri)
        } finally {
            database.close()
        }
    }

    @Test
    fun incrementalIndexCleansOnceAndRetriesRenameDuringLastPublish() = runBlocking {
        lateinit var database: LyricoDatabase
        var cleanups = 0
        var rename = false
        var renamed = false
        database = newLibrary { sql, args ->
            if (sql.trimStart().startsWith("DELETE FROM song_lyric_lines_fts")) cleanups++
            // 在最后一次写入的版本校验前更改 URI，模拟标签解析期间发生重命名。
            if (rename && sql.contains("UPDATE song_lyrics SET lyricSearchText = ?") && args.last() == "66") {
                rename = false
                database.openHelper.writableDatabase.execSQL("UPDATE songs SET uri = 'renamed' WHERE uri = '66'")
                renamed = true
            }
        }
        try {
            val dao = database.songDao()
            val folder = database.folderDao().insert(FolderEntity(path = "/music"))
            val ids = dao.upsertAll((1..66).map { song(folder, it) })
            dao.saveRawLyrics(ids.take(2).map { SongLyricsEntity(it, "旧词", null) })
            LyricFtsIndexer.indexPending(database) { _, _ -> }
            cleanups = 0
            rename = true
            dao.saveRawLyrics(ids.drop(1).map { SongLyricsEntity(it, "新词", null) })
            val progress = mutableListOf<Int>()
            LyricFtsIndexer.indexPending(database) { current, _ -> progress += current }
            assertTrue(renamed)
            assertEquals(1, cleanups)
            assertEquals(listOf(0, 32, 64, 65), progress)
            assertTrue(dao.pendingLyricIds().isEmpty())
            assertEquals(66, dao.getLyricFtsRowCount())
            val search = SongSearchRepositoryImpl(database)
            assertEquals("1", search.searchLyricsForLocalSearch("旧词").first().single().song.uri)
            val matches = search.searchLyricsForLocalSearch("新词").first()
            assertEquals(65, matches.size)
            assertTrue(matches.any { it.song.uri == "renamed" })
        } finally {
            database.close()
        }
    }

    private fun newLibrary(callback: RoomDatabase.QueryCallback? = null) = Room.inMemoryDatabaseBuilder(
        RuntimeEnvironment.getApplication(), LyricoDatabase::class.java
    ).apply {
        if (callback != null) setQueryCallback(callback, Executor { it.run() })
    }.allowMainThreadQueries().build().also {
        LyricoDatabase.configureLibraryIndexes(it.openHelper.writableDatabase)
    }

    private fun song(folder: Long, i: Int) =
        SongEntity(folderId = folder, mediaId = i.toLong(), uri = "$i", filePath = "/$i", fileName = "$i")

    private inline fun <reified T> stub(getter: String, value: Any): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
            check(method.name == getter)
            value
        } as T
}
