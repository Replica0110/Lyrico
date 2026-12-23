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
import com.lonx.lyrico.data.settings.ArtistSplitConfig
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.song.library.LibraryIndexRepository
import com.lonx.lyrico.data.song.library.LibraryIndexRepositoryImpl
import com.lonx.lyrico.data.song.mapper.SongMetadataMapper
import com.lonx.lyrico.data.song.mapper.SortKeyUpdater
import com.lonx.lyrico.data.song.tag.AudioTagRepository
import java.lang.reflect.Proxy
import kotlinx.coroutines.CompletableDeferred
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

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [35], application = Application::class)
class LibraryScanBatchTest {
    @Test
    fun tagReadsFinishWhileFirstBatchIsWritingAndIndexingIsDeferred() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        ShadowContentResolver.registerProviderInternal("music.test", MusicProvider())
        // 超过一批的歌词字符上限，但总文件数小于单批歌曲数上限。
        val raw = "[00:01.00]示例".padEnd(6948, '文')
        val database = Room.inMemoryDatabaseBuilder(context, LyricoDatabase::class.java)
            .allowMainThreadQueries().build()
        try {
            LyricoDatabase.configureLibraryIndexes(database.openHelper.writableDatabase)
            database.folderDao().insert(FolderEntity(
                path = "/music", treeUri = "content://music.test/tree/music", addedBySaf = true
            ))
            val settings = stub<SettingsRepository> { method ->
                when (method) {
                    "getSeparator" -> flowOf("/")
                    "getArtistSplitConfigFlow" -> flowOf(ArtistSplitConfig())
                    "saveLastScanTime" -> Unit
                    else -> error(method)
                }
            }
            val tags = stub<AudioTagRepository> {
                AudioTagData(title = "Title", artist = "Artist", album = "Album", lyrics = raw)
            }
            val delegate = LibraryIndexRepositoryImpl(database, database.songDao(), database.libraryIndexDao(), settings)
            val finishedReading = CompletableDeferred<Unit>()
            val writing = CompletableDeferred<Unit>()
            val indexes = object : LibraryIndexRepository by delegate {
                override suspend fun reindexSongsInTransaction(uris: List<String>, pruneOrphans: Boolean) {
                    writing.complete(Unit)
                    withTimeout(10_000) { finishedReading.await() }
                    delegate.reindexSongsInTransaction(uris, pruneOrphans)
                }
            }
            val repository = LibraryScanRepositoryImpl(
                context, database, MediaScanner(context), settings, tags, SongMetadataMapper(SortKeyUpdater()),
                indexes, stub<AppLogRepository> { Unit }, LibraryOperationLock()
            )
            val request = LibraryScanRequest(fullRescan = false, removeMissingSafFolders = false, ignoreShortAudio = false)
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
        } finally {
            database.close()
        }
    }

    private inline fun <reified T> stub(crossinline call: (String) -> Any): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
            call(method.name)
        } as T

    private class MusicProvider : ContentProvider() {
        override fun onCreate() = true
        override fun query(
            uri: Uri, projection: Array<out String>?, selection: String?,
            selectionArgs: Array<out String>?, sortOrder: String?
        ) = MatrixCursor(projection!!).apply {
            if (uri.lastPathSegment == "children") {
                repeat(489) { addRow(arrayOf<Any>("music/$it", "$it.mp3", "audio/mpeg", 10000L, 42L)) }
            } else addRow(arrayOf("music", DocumentsContract.Document.MIME_TYPE_DIR))
        }
        override fun getType(uri: Uri): String? = null
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
        override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0
    }
}
