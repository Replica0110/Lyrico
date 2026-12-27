package com.lonx.lyrico.ui.screens.album

import android.app.Application
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.lifecycle.viewModelScope
import com.lonx.lyrico.data.batch.BatchTaskRepository
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.db.entity.AlbumEntity
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.file.BatchSongFileOperationItem
import com.lonx.lyrico.data.song.file.BatchSongFileOperationResult
import com.lonx.lyrico.data.song.file.DeleteSongFileResult
import com.lonx.lyrico.data.song.file.SongFileRepository
import com.lonx.lyrico.data.song.library.LibraryIndexRepository
import com.lonx.lyrico.data.song.library.SongLibraryRepository
import com.lonx.lyrico.data.song.scan.LibraryOperationLock
import com.lonx.lyrico.domain.song.usecase.DeleteSongsUseCase
import com.lonx.lyrico.domain.song.usecase.RenameSongUseCase
import com.lonx.lyrico.domain.song.usecase.SaveAudioTagsUseCase
import com.lonx.lyrico.platform.audio.ReplayGainScanner
import com.lonx.lyrico.ui.SharedSelectionManager
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.TopMessageState
import com.lonx.lyrico.ui.navigation.AlbumDetailDestination
import com.lonx.lyrico.ui.navigation.AppNavigationHost
import com.lonx.lyrico.ui.navigation.AppNavigator
import com.lonx.lyrico.ui.navigation.LibraryHomeDestination
import com.lonx.lyrico.ui.screens.library.SongSelectionViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.lang.reflect.Proxy

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
class LibraryDetailDeletionTest {
    private val operationLock = LibraryOperationLock()
    private val selection = SharedSelectionManager()
    private val loaded = mutableListOf<Long>()
    private val removed = mutableListOf<String>()
    private val track = SongListRow(
        id = 1, folderId = 1, mediaId = 1, source = "MEDIA_STORE", uri = "content://media/external/audio/media/1",
        filePath = "/Music/1.flac", fileName = "1.flac", fileSize = 0, fileExtension = "flac",
        title = "Track", artist = "Artist", albumArtist = "Artist", album = "Album",
        discNumber = null, trackerNumber = null, genre = null, date = null,
        durationMilliseconds = 0, bitrate = 0, sampleRate = 0, channels = 0,
        fileLastModified = 0, fileAdded = 0, titleGroupKey = "#", artistGroupKey = "#", albumGroupKey = "#",
    )
    private val failed = track.copy(id = 2, uri = "content://media/external/audio/media/2")
    private val missing = track.copy(id = 3, uri = "content://media/external/audio/media/3")
    private val other = track.copy(id = 4, uri = "content://media/external/audio/media/4", album = "Other")

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun waitingForDeletionDisablesSongActionsButKeepsBackAvailable() {
        for (engine in UiEngine.entries) {
            val actions = createViewModel()
            val messages = TopMessageState()
            val app = koinApplication {
                modules(module {
                    viewModel { actions }
                    viewModel { AlbumDetailViewModel(indexes, 1) }
                    viewModel {
                        SongSelectionViewModel(
                            DeleteSongsUseCase(files, library, operationLock),
                            RenameSongUseCase(files, library, operationLock),
                            selection,
                        )
                    }
                    single { stub<BatchTaskRepository> { _, _ -> emptyList<Nothing>() } }
                })
            }
            lateinit var home: AppNavigator
            try {
                withDialogs(engine, content = {
                    KoinIsolatedContext(app) {
                        CompositionLocalProvider(LocalTopMessages provides messages) {
                            AppNavigationHost(LibraryHomeDestination) { page, navigator ->
                                if (page is AlbumDetailDestination) {
                                    AlbumDetailScreen(navigator, page.albumId)
                                } else {
                                    home = navigator
                                    BasicText("Home")
                                }
                            }
                        }
                    }
                }) {
                    home.navigate(AlbumDetailDestination(1))
                    frames()
                    fun row() = generateSequence(findLabel("Track")) { it.parent }
                    assertTrue(row().any { SemanticsActions.OnClick in it.config })
                    runBlocking {
                        operationLock.withLock {
                            actions.deleteAlbum(1, listOf(track))
                            frames()
                            assertTrue(row().any { SemanticsProperties.Disabled in it.config })
                            assertFalse(row().any {
                                SemanticsActions.OnClick in it.config || SemanticsActions.OnLongClick in it.config
                            })
                            swipe(310f, 50f, findLabel("Track").boundsInRoot.center.y)
                            assertFalse(selection.isSelectionMode.value)
                            pressBack()
                            frames()
                            assertTrue("Home" in texts())
                        }
                    }
                }
            } finally {
                app.close()
            }
        }
    }

    @Test
    fun onlyCompleteDeletionAllowsAutomaticReturn() = runBlocking {
        val viewModel = createViewModel()
        selection.selectAll(setOf(track.uri, missing.uri, failed.uri))
        viewModel.deleteAlbum(1, listOf(track, failed, missing))
        assertNull(viewModel.uiState.value.deletedAlbumId)
        assertTrue(viewModel.deletingAlbumIds.value.isEmpty())
        assertEquals(listOf(track.uri, missing.uri), removed)
        assertEquals(setOf(failed.uri), selection.selectedUris.value)
        operationLock.withLock {
            viewModel.deleteAlbum(1, listOf(track))
            assertEquals(setOf(1L), viewModel.deletingAlbumIds.value)
            selection.selectSwipeRange(track.uri, listOf(track.uri))
            selection.toggle(failed.uri)
        }
        assertEquals(1L, viewModel.uiState.value.deletedAlbumId)
        assertTrue(viewModel.deletingAlbumIds.value.isEmpty())
        assertTrue(selection.selectedUris.value.isEmpty())
        assertNull(selection.swipeAnchorUri.value)
        assertFalse(selection.isSelectionMode.value)
    }

    @Test
    fun confirmationsAreDeduplicatedByAlbumAcrossPagesBeforeLoadingSongs() = runBlocking {
        val list = createViewModel()
        val detail = createViewModel()
        operationLock.withLock {
            list.deleteAlbum(1)
            list.deleteAlbum(1)
            detail.deleteAlbum(1, listOf(track))
            list.deleteAlbum(2)
            assertEquals(listOf(1L, 2L), loaded)
            assertEquals(setOf(1L, 2L), detail.deletingAlbumIds.value)
        }
        assertEquals(listOf(track.uri, other.uri), removed)
        assertNull(detail.uiState.value.deletedAlbumId)
        assertTrue(list.deletingAlbumIds.value.isEmpty())
    }

    @Test
    fun confirmedDeletionFinishesAfterLeavingAndPreservesTheNewPagesSelection() = runBlocking {
        val detail = createViewModel()
        val list = createViewModel()
        operationLock.withLock {
            detail.deleteAlbum(1, listOf(track))
            detail.deleteAlbum(1, listOf(track))
            detail.viewModelScope.cancel()
            list.deleteAlbum(1)
            selection.toggle(track.uri)
            selection.selectSwipeRange(other.uri, listOf(other.uri))
        }
        assertTrue(loaded.isEmpty())
        assertEquals(listOf(track.uri), removed)
        assertEquals(setOf(other.uri), selection.selectedUris.value)
        assertEquals(other.uri, selection.swipeAnchorUri.value)
        assertTrue(selection.isSelectionMode.value)
        assertTrue(list.deletingAlbumIds.value.isEmpty())
    }

    @Test
    fun failedQueryDoesNotBlockAnotherConfirmation() {
        val viewModel = createViewModel()
        viewModel.deleteAlbum(3)
        assertTrue(viewModel.deletingAlbumIds.value.isEmpty())
        assertNull(viewModel.uiState.value.deletedAlbumId)
        viewModel.deleteAlbum(3, listOf(track))
        assertEquals(3L, viewModel.uiState.value.deletedAlbumId)
    }

    private val files = stub<SongFileRepository> { method, arguments ->
        check(method == "deleteFiles")
        val songs = (arguments.first() as List<*>).filterIsInstance<SongListRow>()
        BatchSongFileOperationResult(songs.map { song ->
            val result = when (song) {
                failed -> DeleteSongFileResult.Failed(IllegalStateException())
                missing -> DeleteSongFileResult.AlreadyMissing
                else -> DeleteSongFileResult.Deleted
            }
            BatchSongFileOperationItem(song, result)
        })
    }
    private val library = stub<SongLibraryRepository> { method, arguments ->
        check(method == "deleteSongsByUris")
        removed += (arguments.first() as List<*>).filterIsInstance<String>()
        Unit
    }
    private val indexes = stub<LibraryIndexRepository> { method, arguments ->
        val id = arguments.first() as Long
        when (method) {
            "observeAlbumById" -> flowOf(AlbumEntity(id, "Album", "Artist", "album"))
            "observeSongsByAlbumId" -> flowOf(listOf(track))
            "observeArtistsByAlbumId", "observeArtistCoverCandidatesByAlbumId" -> flowOf(emptyList<Nothing>())
            "getSongsByAlbumId" -> {
                loaded += id
                when (id) {
                    1L -> listOf(track)
                    2L -> listOf(other)
                    else -> error("Missing album")
                }
            }
            else -> error(method)
        }
    }
    private val deletions = AlbumDeletionManager(
        indexes, DeleteSongsUseCase(files, library, operationLock), selection,
        appScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined),
    )

    private fun createViewModel(): AlbumActionsViewModel {
        return AlbumActionsViewModel(
            libraryIndexRepository = indexes,
            deletions = deletions,
            saveAudioTagsUseCase = SaveAudioTagsUseCase(library, stub(), stub()),
            replayGainScanner = ReplayGainScanner(RuntimeEnvironment.getApplication()),
            settingsRepository = stub(),
        )
    }

    private inline fun <reified T> stub(
        crossinline action: (String, Array<out Any?>) -> Any? = { name, _ -> error(name) },
    ): T = Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, arguments ->
        action(method.name, arguments.orEmpty())
    } as T
}
