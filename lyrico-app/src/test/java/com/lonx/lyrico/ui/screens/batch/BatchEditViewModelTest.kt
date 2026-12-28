package com.lonx.lyrico.ui.screens.batch

import android.app.Application
import android.os.Looper
import androidx.lifecycle.viewModelScope
import com.lonx.lyrico.R
import com.lonx.lyrico.data.batch.BatchTaskRepository
import com.lonx.lyrico.data.batch.BatchTaskType
import com.lonx.lyrico.data.db.dao.SongFileRow
import com.lonx.lyrico.data.db.dao.SongMetadataRow
import com.lonx.lyrico.data.editfield.EditFieldConfigRepository
import com.lonx.lyrico.data.song.library.SongLibraryRepository
import com.lonx.lyrico.ui.SharedSelectionManager
import com.lonx.lyrico.ui.UiMessage
import com.lonx.lyrico.worker.BatchTaskScheduler
import com.lonx.lyrico.worker.processor.EditTagsTaskConfig
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancel
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.lang.reflect.Proxy
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, manifest = Config.NONE)
class BatchEditViewModelTest {
    private val application = RuntimeEnvironment.getApplication()
    private val pendingSongs = CompletableDeferred<List<SongFileRow>>()
    private var songRequests = 0
    private val submitted = mutableListOf<EditTagsTaskConfig>()
    private val library = object : SongLibraryRepository by stub<SongLibraryRepository>() {
        override suspend fun getSongsWithTags(uris: List<String>) = emptyList<SongMetadataRow>()

        override suspend fun getBatchTaskSongs(uris: List<String>): List<SongFileRow> {
            songRequests++
            return pendingSongs.await()
        }
    }
    private val tasks = object : BatchTaskRepository by stub<BatchTaskRepository>() {
        override suspend fun getRunningTaskByType(type: BatchTaskType) = null

        override suspend fun createTask(
            type: BatchTaskType, songs: List<SongFileRow>, configJson: String?
        ): String {
            submitted += Json.decodeFromString<EditTagsTaskConfig>(requireNotNull(configJson))
            error("Could not create task")
        }
    }
    private val model = BatchEditViewModel(
        library, stub(), stub(), SharedSelectionManager().apply { setUris(setOf("song")) },
        tasks, BatchTaskScheduler(application, tasks), EditFieldConfigRepository(application),
    )

    @Test
    fun saveFreezesTheDraftBeforeReadingSettingsAndUnlocksAfterSchedulingFails() {
        model.updateField(BatchEditField.TITLE, "Submitted")
        model.updateLyricsOffset(300)
        model.saveBatchEdit()
        assertTrue(model.uiState.value.isSaving)
        assertTrue(model.uiState.value.saveProgressBottomSheet)
        model.updateLyricsOffset(400)
        model.updateField(BatchEditField.TITLE, "Later")
        model.saveBatchEdit()
        assertEquals(300L, model.uiState.value.lyricsOffset)

        waitUntil { songRequests > 0 }
        model.updateLyricsOffset(500)
        pendingSongs.complete(listOf(SongFileRow(1, "song", "/song.flac", "song.flac")))
        waitUntil { !model.uiState.value.isSaving }

        assertEquals(1, songRequests)
        assertEquals(EditTagsTaskConfig(title = "Submitted", lyricsOffset = "300"), submitted.single())
        assertEquals(300L, model.uiState.value.lyricsOffset)
        assertFalse(model.uiState.value.saveProgressBottomSheet)
        assertEquals(R.string.msg_save_failed_with_reason, (model.uiState.value.errorMessage as UiMessage.StringResource).resId)
        model.updateLyricsOffset(600)
        assertEquals(600L, model.uiState.value.lyricsOffset)
    }

    @Test
    fun abortAndEmptySelectionBothAllowAnotherEdit() {
        model.updateLyricsOffset(300)
        model.saveBatchEdit()
        waitUntil { songRequests > 0 }
        model.abortSave()
        assertFalse(model.uiState.value.isSaving)
        assertFalse(model.uiState.value.saveProgressBottomSheet)
        assertNull(model.uiState.value.errorMessage)

        model.updateLyricsOffset(400)
        model.saveBatchEdit()
        pendingSongs.complete(emptyList())
        waitUntil { !model.uiState.value.isSaving }
        assertEquals(2, songRequests)
        assertTrue(submitted.isEmpty())
        assertEquals(400L, model.uiState.value.lyricsOffset)
        assertFalse(model.uiState.value.saveProgressBottomSheet)
        assertEquals(R.string.no_song_selected, (model.uiState.value.errorMessage as UiMessage.StringResource).resId)
        model.updateLyricsOffset(500)
        assertEquals(500L, model.uiState.value.lyricsOffset)
    }

    @After
    fun close() = model.viewModelScope.cancel()

    private fun waitUntil(condition: () -> Boolean) {
        val start = System.nanoTime()
        val main = shadowOf(Looper.getMainLooper())
        while (!condition()) {
            check(System.nanoTime() - start < TimeUnit.SECONDS.toNanos(5))
            main.idle()
            Thread.yield()
        }
    }

    private inline fun <reified T> stub(): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
            error("Unexpected call to $method")
        } as T
}
