package com.lonx.lyrico.ui.screens.album

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.song.file.BatchSongFileOperationItem
import com.lonx.lyrico.data.song.file.BatchSongFileOperationResult
import com.lonx.lyrico.data.song.file.DeleteSongFileResult
import com.lonx.lyrico.data.song.file.SongFileRepository
import com.lonx.lyrico.data.song.library.SongLibraryRepository
import com.lonx.lyrico.data.song.scan.LibraryOperationLock
import com.lonx.lyrico.domain.song.usecase.DeleteSongsUseCase
import com.lonx.lyrico.domain.song.usecase.SaveAudioTagsUseCase
import com.lonx.lyrico.platform.audio.ReplayGainScanner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.lang.reflect.Proxy

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, manifest = Config.NONE)
class LibraryDetailDeletionTest {
    private val operationLock = LibraryOperationLock()
    private val removed = mutableListOf<String>()
    private val track = SongListRow(
        id = 1, folderId = 1, mediaId = 1, source = "MEDIA_STORE", uri = "content://media/external/audio/media/1",
        filePath = "/Music/1.flac", fileName = "1.flac", fileSize = 0, fileExtension = "flac",
        title = "Track", artist = "Artist", albumArtist = "Artist", album = "Album",
        discNumber = null, trackerNumber = null, genre = null, date = null,
        durationMilliseconds = 0, bitrate = 0, sampleRate = 0, channels = 0,
        fileLastModified = 0, fileAdded = 0, titleGroupKey = "#", artistGroupKey = "#", albumGroupKey = "#",
    )

    @Test
    fun onlyCompleteDeletionAllowsAutomaticReturn() = runBlocking {
        val viewModel = viewModel()
        viewModel.deleteAlbum(listOf(track, track.copy(id = 2, uri = "content://media/external/audio/media/2")))
        assertEquals(AlbumDeleteState.Idle, viewModel.uiState.value.deleteState)
        assertEquals(listOf(track.uri), removed)
        operationLock.withLock {
            viewModel.deleteAlbum(listOf(track))
            assertEquals(AlbumDeleteState.Deleting, viewModel.uiState.value.deleteState)
        }
        assertEquals(AlbumDeleteState.Deleted, viewModel.uiState.value.deleteState)
    }

    @Test
    fun confirmedDeletionFinishesAfterLeavingThePage() = runBlocking {
        val viewModel = viewModel()
        operationLock.withLock {
            viewModel.deleteAlbum(listOf(track))
            viewModel.viewModelScope.cancel()
        }
        assertEquals(listOf(track.uri), removed)
    }

    private fun viewModel(): AlbumActionsViewModel {
        val files = stub<SongFileRepository> { method, arguments ->
            check(method == "deleteFiles")
            val songs = (arguments.first() as List<*>).filterIsInstance<SongListRow>()
            BatchSongFileOperationResult(songs.map { song ->
                val result = if (song == track) DeleteSongFileResult.Deleted
                else DeleteSongFileResult.Failed(IllegalStateException())
                BatchSongFileOperationItem(song, result)
            })
        }
        val library = stub<SongLibraryRepository> { method, arguments ->
            check(method == "deleteSongsByUris")
            removed += (arguments.first() as List<*>).filterIsInstance<String>()
            Unit
        }
        return AlbumActionsViewModel(
            libraryIndexRepository = stub(),
            deleteSongsUseCase = DeleteSongsUseCase(files, library, operationLock),
            saveAudioTagsUseCase = SaveAudioTagsUseCase(library, stub(), stub()),
            replayGainScanner = ReplayGainScanner(RuntimeEnvironment.getApplication()),
            settingsRepository = stub(),
            appScope = CoroutineScope(Dispatchers.Unconfined),
        )
    }

    private inline fun <reified T> stub(
        crossinline action: (String, Array<out Any?>) -> Any? = { name, _ -> error(name) },
    ): T = Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, arguments ->
        action(method.name, arguments.orEmpty())
    } as T
}
