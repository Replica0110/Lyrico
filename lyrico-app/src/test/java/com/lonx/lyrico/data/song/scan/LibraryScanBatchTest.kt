package com.lonx.lyrico.data.song.scan

import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.database.MatrixCursor
import android.net.Uri
import android.provider.DocumentsContract
import androidx.room.Room
import com.lonx.audiotag.model.AudioTagData
import com.lonx.lyrico.data.db.LyricoDatabase
import com.lonx.lyrico.data.db.entity.FolderEntity
import com.lonx.lyrico.data.log.AppLogRepository
import com.lonx.lyrico.data.log.AppLogType
import com.lonx.lyrico.data.settings.ArtistSplitConfig
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.song.library.LibraryIndexRepository
import com.lonx.lyrico.data.song.library.LibraryIndexRepositoryImpl
import com.lonx.lyrico.data.song.mapper.SongMetadataMapper
import com.lonx.lyrico.data.song.mapper.SortKeyUpdater
import com.lonx.lyrico.data.song.tag.AudioTagReadOptions
import com.lonx.lyrico.data.song.tag.AudioTagRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver
import java.lang.reflect.Proxy

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [35], application = Application::class)
class LibraryScanBatchTest {
    private val request = LibraryScanRequest(fullRescan = false, removeMissingSafFolders = false, ignoreShortAudio = false)
    private val settings = stub<SettingsRepository> { method ->
        when (method) {
            "getSeparator" -> flowOf("/")
            "getArtistSplitConfigFlow" -> flowOf(ArtistSplitConfig())
            "getArtistIndexRebuildPending" -> flowOf(false)
            "markArtistIndexRebuilt", "saveLastScanTime" -> Unit
            else -> error(method)
        }
    }

    @Test
    fun tagReadsFinishWhileFirstBatchIsWritingAndIndexingIsDeferred() = runBlocking {
        // 超过一批的歌词字符上限，但总文件数小于单批歌曲数上限。
        val raw = "[00:01.00]示例".padEnd(6948, '文')
        withLibrary(489) { database, delegate ->
            val finishedReading = CompletableDeferred<Unit>()
            val writing = CompletableDeferred<Unit>()
            val indexes = object : LibraryIndexRepository by delegate {
                override suspend fun reindexSongsInTransaction(uris: List<String>, pruneOrphans: Boolean) {
                    writing.complete(Unit)
                    withTimeout(10_000) { finishedReading.await() }
                    delegate.reindexSongsInTransaction(uris, pruneOrphans)
                }
            }
            val repository = scanner(database, indexes) {
                AudioTagData(title = "Title", artist = "Artist", album = "Album", lyrics = raw)
            }
            val progress = mutableListOf<LibraryScanProgress>()
            val result = repository.synchronize(request) {
                progress += it
                if (it.stage == LibraryScanStage.READING_METADATA && it.current == 489) {
                    withTimeout(10_000) { writing.await() }
                    finishedReading.complete(Unit)
                }
            }
            assertTrue(result.failures.toString(), result.failures.isEmpty())
            assertEquals(489, result.inserted)
            assertEquals((0..489).toList(), progress.filter { it.stage == LibraryScanStage.READING_METADATA }.map { it.current })
            assertEquals(listOf(LibraryScanStage.WRITING_DATABASE, LibraryScanStage.FINISHED), progress.takeLast(2).map { it.stage })
            assertEquals(489, progress[progress.lastIndex - 1].current)
            assertEquals(489, progress[progress.lastIndex - 1].total)
            assertEquals(489, database.songDao().getSongCount())
            assertEquals(489, database.songDao().pendingLyricIds().size)
            assertEquals(0, database.songDao().getLyricFtsRowCount())
            val library = database.libraryIndexDao()
            val artist = library.getArtists().single()
            val album = library.getAlbums().single()
            assertEquals(489, artist.songCount)
            assertEquals(489, album.songCount)
            assertEquals(489, library.getSongsByArtistId(artist.id).size)
            assertEquals(489, library.getSongsByAlbumId(album.id).size)
            val second = repository.synchronize(request)
            assertEquals(489, second.skipped)
            assertEquals(0, second.updated)
            val edited = database.songDao().getAllSyncInfo().first().uri
            val song = requireNotNull(database.songDao().getSongByUri(edited))
            database.songDao().update(song.copy(artist = "Other artist", album = "Other album"))
            delegate.reindexSongsInTransaction(listOf(edited))
            assertEquals(488, library.getArtists().single { it.id == artist.id }.songCount)
            assertEquals(488, library.getAlbums().single { it.id == album.id }.songCount)
            assertEquals(1, library.getArtists().single { it.name == "Other artist" }.songCount)
            assertEquals(1, library.getAlbums().single { it.name == "Other album" }.songCount)
        }
    }

    @Test
    fun bomInOneTagDoesNotRollBackTheBatchOrSplitGroups() = runBlocking {
        withLibrary(880) { database, indexes ->
            val regular = AudioTagData(artist = "客席", album = "专辑", albumArtist = "主唱")
            val unusual = AudioTagData(
                artist = "主唱 / \uFEFF客席 / \uFEFF",
                album = " \uFEFF专辑",
                albumArtist = " \uFEFF主唱"
            )
            val repository = scanner(database, indexes) { if (it == "0.mp3") unusual else regular }
            val result = repository.synchronize(request)
            assertTrue(result.failures.toString(), result.failures.isEmpty())
            assertEquals(880, result.inserted)
            assertEquals(880, database.songDao().getSongCount())
            assertEquals(880, database.folderDao().getSafFolders().single().songCount)
            val library = database.libraryIndexDao()
            suspend fun checkGroups() {
                val artists = library.getArtists()
                assertEquals(mapOf("主唱" to 1, "客席" to 880), artists.associate { it.name to it.songCount })
                for (artist in artists) {
                    assertEquals(1, artist.albumCount)
                    assertEquals(artist.albumCount, library.getAlbumsByArtistId(artist.id).size)
                }
                val original = library.getSongsByArtistId(artists.single { it.name == "主唱" }.id).single()
                assertEquals(unusual.artist, original.artist)
                assertEquals(unusual.album, original.album)
                assertEquals(unusual.albumArtist, original.albumArtist)
                val album = library.getAlbums().single()
                assertEquals("专辑", album.name)
                assertEquals("主唱", album.albumArtist)
                assertEquals(880, album.songCount)
            }
            checkGroups()
            assertEquals(880, repository.synchronize(request).skipped)
            assertEquals(880, repository.synchronize(request.copy(fullRescan = true)).updated)
            checkGroups()
            indexes.rebuildAllIndexes()
            checkGroups()
        }
    }

    @Test
    fun albumCountTracksDistinctAlbumIdsAfterAnAlbumOnlyRebuild() = runBlocking {
        withLibrary(3) { database, indexes ->
            val repository = scanner(database, indexes) { fileName ->
                when (fileName) {
                    "0.mp3" -> AudioTagData(artist = "客席", album = "同名", albumArtist = "甲")
                    "1.mp3" -> AudioTagData(artist = "客席", album = "同名", albumArtist = "乙")
                    else -> AudioTagData(artist = "客席")
                }
            }
            repository.synchronize(request)
            val library = database.libraryIndexDao()
            val artist = library.getArtists().single()
            assertEquals(3, artist.songCount)
            assertEquals(2, artist.albumCount)
            assertEquals(2, library.getAlbumsByArtistId(artist.id).size)

            val uri = library.getSongsByArtistId(artist.id).single { it.albumArtist == "乙" }.uri
            val song = requireNotNull(database.songDao().getSongByUri(uri))
            database.songDao().update(song.copy(albumArtist = "甲"))
            indexes.rebuildAlbumIndex()
            assertEquals(1, library.getArtists().single().albumCount)
            assertEquals(1, library.getAlbumsByArtistId(artist.id).size)
        }
    }

    @Test
    fun albumArtistsFollowVisibleTracksAndSplitIndexRatherThanAlbumArtistText() = runBlocking {
        withLibrary(5) { database, indexes ->
            scanner(database, indexes) { fileName ->
                when (fileName) {
                    "0.mp3" -> AudioTagData(artist = "主唱 / 客席", album = "同名", albumArtist = "甲")
                    "1.mp3" -> AudioTagData(artist = "主唱", album = "同名", albumArtist = "甲")
                    "2.mp3" -> AudioTagData(artist = "客席", album = "另一张")
                    "3.mp3" -> AudioTagData(artist = "主唱", album = "另一张")
                    else -> AudioTagData(artist = "其他", album = "同名", albumArtist = "乙")
                }
            }.synchronize(request)
            val library = database.libraryIndexDao()
            val album = library.getAlbums().single { it.albumArtist == "甲" }
            suspend fun checkArtists(names: Set<String>, candidateCount: Int) {
                val artists = library.getArtistsByAlbumId(album.id)
                assertEquals(names.sorted(), artists.map { it.name }.sorted())
                val ids = artists.map { it.id }
                val candidates = library.getArtistCoverCandidatesByAlbumId(album.id)
                assertEquals(candidateCount, candidates.size)
                assertEquals(library.getArtistCoverCandidates().filter { it.artistId in ids }, candidates)
            }
            checkArtists(setOf("主唱", "客席"), candidateCount = 5)
            val uri = library.getSongsByAlbumId(album.id).single { it.artist == "主唱 / 客席" }.uri
            val song = requireNotNull(database.songDao().getSongByUri(uri))
            database.songDao().update(song.copy(artist = "主唱"))
            indexes.reindexSongsInTransaction(listOf(uri))
            checkArtists(setOf("主唱"), candidateCount = 3)
            database.openHelper.writableDatabase.execSQL("UPDATE folders SET isIgnored = 1")
            checkArtists(emptySet(), candidateCount = 0)
        }
    }

    @Test
    fun pendingSplitRulesOnlyRebuildArtistsWithTheCurrentIndexVersion() = runBlocking {
        withLibrary(1) { database, indexes ->
            scanner(database, indexes) { AudioTagData(artist = "甲 / 乙", album = "专辑") }.synchronize(request)
            val library = database.libraryIndexDao()
            assertEquals(2, library.getArtists().size)
            val albumId = library.getAlbums().single().id
            val config = ArtistSplitConfig(separators = emptyList())
            val pendingSettings = object : SettingsRepository by settings {
                override val artistSplitConfigFlow = flowOf(config)
                override val artistIndexRebuildPending = MutableStateFlow(true)
                override suspend fun getLibraryIndexVersion() = 5
                override suspend fun markArtistIndexRebuilt(indexedConfig: ArtistSplitConfig) {
                    assertEquals(config, indexedConfig)
                    artistIndexRebuildPending.value = false
                }
            }
            val current = LibraryIndexRepositoryImpl(database, database.songDao(), library, pendingSettings)
            current.ensureIndexesCurrent()
            val artist = library.getArtists().single()
            assertEquals("甲 / 乙", artist.name)
            assertEquals(albumId, library.getAlbums().single().id)
            current.ensureIndexesCurrent()
            assertEquals(artist.id, library.getArtists().single().id)
        }
    }

    @Test
    fun versionFourIndexesAreRebuiltOnceFromStoredTags() = runBlocking {
        withLibrary(2) { database, indexes ->
            val repository = scanner(database, indexes) { fileName ->
                val suffix = if (fileName == "0.mp3") "\uFEFF" else ""
                AudioTagData(artist = "客席$suffix", album = "专辑$suffix")
            }
            repository.synchronize(request)
            val library = database.libraryIndexDao()
            // 模拟旧版已保存的分组键，歌曲保留原始标签。
            val db = database.openHelper.writableDatabase
            db.execSQL("UPDATE artists SET normalizedName = '客席' || char(65279)")
            db.execSQL("UPDATE albums SET normalizedKey = '专辑' || char(65279) || char(0)")
            val oldSettings = object : SettingsRepository by settings {
                var version = 4
                override suspend fun getLibraryIndexVersion() = version
                override suspend fun saveLibraryIndexVersion(version: Int) {
                    this.version = version
                }
            }
            val upgraded = LibraryIndexRepositoryImpl(database, database.songDao(), library, oldSettings)
            upgraded.ensureIndexesCurrent()
            assertEquals(5, oldSettings.version)
            val artist = library.getArtists().single()
            val album = library.getAlbums().single()
            assertEquals("客席", artist.normalizedName)
            assertEquals("专辑\u0000", album.normalizedKey)
            assertEquals(2, artist.songCount)
            assertEquals(2, album.songCount)
            assertEquals(1, artist.albumCount)
            upgraded.ensureIndexesCurrent()
            assertEquals(artist.id, library.getArtists().single().id)
            assertEquals(album.id, library.getAlbums().single().id)
        }
    }

    @Test
    fun failedBackgroundWriteLogsTheOriginalErrorAfterRollback() = runBlocking {
        withLibrary(501) { database, delegate ->
            val indexes = object : LibraryIndexRepository by delegate {
                override suspend fun reindexSongsInTransaction(uris: List<String>, pruneOrphans: Boolean) {
                    error("index failed")
                }
            }
            val failures = mutableListOf<String?>()
            val log = object : AppLogRepository by stub<AppLogRepository>({ Unit }) {
                override suspend fun logException(
                    type: AppLogType, tag: String, message: String, throwable: Throwable, relatedId: String?
                ) {
                    currentCoroutineContext().ensureActive()
                    failures.add(throwable.message)
                }
            }
            val repository = scanner(database, indexes, log) { AudioTagData(title = "Title") }
            val failure = runCatching { repository.synchronize(request) }.exceptionOrNull()
            assertEquals("index failed", failure?.message)
            assertEquals(listOf("index failed"), failures)
            assertEquals(0, database.songDao().getSongCount())
        }
    }

    private suspend fun withLibrary(
        fileCount: Int,
        test: suspend (LyricoDatabase, LibraryIndexRepository) -> Unit
    ) {
        val context = RuntimeEnvironment.getApplication()
        ShadowContentResolver.registerProviderInternal("music.test", MusicProvider(fileCount))
        val database = Room.inMemoryDatabaseBuilder(context, LyricoDatabase::class.java)
            .allowMainThreadQueries().build()
        try {
            LyricoDatabase.configureLibraryIndexes(database.openHelper.writableDatabase)
            database.folderDao().insert(FolderEntity(
                path = "/music", treeUri = "content://music.test/tree/music", addedBySaf = true
            ))
            test(database, LibraryIndexRepositoryImpl(database, database.songDao(), database.libraryIndexDao(), settings))
        } finally {
            database.close()
        }
    }

    private fun scanner(
        database: LyricoDatabase,
        indexes: LibraryIndexRepository,
        log: AppLogRepository = stub { Unit },
        readTags: (String?) -> AudioTagData
    ): LibraryScanRepository {
        val context = RuntimeEnvironment.getApplication()
        val tags = object : AudioTagRepository by stub<AudioTagRepository>({ error(it) }) {
            override suspend fun read(uri: String, options: AudioTagReadOptions) = readTags(options.fileName)
        }
        return LibraryScanRepositoryImpl(
            context, database, MediaScanner(context), settings, tags, SongMetadataMapper(SortKeyUpdater()),
            indexes, log, LibraryOperationLock()
        )
    }

    private inline fun <reified T> stub(crossinline call: (String) -> Any): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
            call(method.name)
        } as T

    private class MusicProvider(private val fileCount: Int) : ContentProvider() {
        override fun onCreate() = true
        override fun query(
            uri: Uri, projection: Array<out String>?, selection: String?,
            selectionArgs: Array<out String>?, sortOrder: String?
        ) = MatrixCursor(projection!!).apply {
            if (uri.lastPathSegment == "children") {
                repeat(fileCount) { addRow(arrayOf<Any>("music/$it", "$it.mp3", "audio/mpeg", 10000L, 42L)) }
            } else addRow(arrayOf("music", DocumentsContract.Document.MIME_TYPE_DIR))
        }
        override fun getType(uri: Uri): String? = null
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
        override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0
    }
}
