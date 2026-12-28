package com.lonx.lyrico.ui.screens.edit

import android.app.Application
import android.os.Looper
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.lonx.audiotag.model.AudioTagData
import com.lonx.audiotag.model.CustomTagField
import com.lonx.lyrico.data.db.entity.SongEntity
import com.lonx.lyrico.data.editfield.EditFieldConfigRepository
import com.lonx.lyrico.data.log.AppLogRepository
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.song.library.SongLibraryRepository
import com.lonx.lyrico.data.song.tag.AudioTagMutation
import com.lonx.lyrico.data.song.tag.AudioTagReadOptions
import com.lonx.lyrico.data.song.tag.AudioTagRepository
import com.lonx.lyrico.data.song.tag.AudioTagWriteResult
import com.lonx.lyrico.domain.song.usecase.ReadAudioTagsUseCase
import com.lonx.lyrico.domain.song.usecase.SaveAudioTagsUseCase
import com.lonx.lyrico.platform.audio.ReplayGainScanner
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.IOException
import java.lang.reflect.Proxy

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, manifest = Config.NONE)
class EditMetadataReadTest {
    private val uri = "content://media/external/audio/media/1"
    private var song: SongEntity? = null
    private val reads = mutableListOf<AudioTagReadOptions>()
    private var load: suspend () -> AudioTagData = { AudioTagData(title = "Read ${reads.size}") }
    private var save: suspend () -> AudioTagWriteResult = { error("Unexpected tag write") }
    private lateinit var editor: EditMetadataViewModel
    private lateinit var fields: EditFieldConfigRepository

    @Test
    fun unchangedLibraryEntryReusesTagsAndChangedEntryRefreshesWithoutDiscardingDraft() {
        val entry = SongEntity(
            folderId = 1, mediaId = 1, uri = uri, filePath = "/Music/A.flac", fileName = "A.flac",
        )
        song = entry
        editor.readMetadata(uri)
        song = entry.copy()
        editor.readMetadata(uri)
        assertEquals(AudioTagReadOptions(strict = true, fileName = "A.flac"), reads.single())

        editor.updateTag { copy(title = "Draft") }
        val updated = entry.copy(dbUpdateTime = entry.dbUpdateTime + 1)
        song = updated
        editor.readMetadata(uri)
        assertEquals(2, reads.size)
        val state = editor.uiState.value
        assertEquals("Read 2", state.songInfo?.tagData?.title)
        assertEquals("Read 1", state.originalTagData?.title)
        assertEquals("Draft", state.editingTagData?.title)
        assertTrue(state.isEditing)

        // SongEntity.equals 不比较 fileSize，同一时间戳下大小改变也需要重新读标签。
        song = updated.copy(fileSize = updated.fileSize + 1)
        editor.readMetadata(uri)
        editor.readMetadata(uri)
        assertEquals(3, reads.size)
        assertEquals("Draft", editor.uiState.value.editingTagData?.title)
    }

    @Test
    fun externalFileSharesPendingAndCompletedReadOnlyForTheSameUri() {
        val pending = CompletableDeferred<AudioTagData>()
        load = { pending.await() }
        editor.readMetadata(uri)
        editor.readMetadata(uri)
        assertNull(reads.single().fileName)
        pending.complete(AudioTagData(title = "External"))
        assertEquals("External", editor.uiState.value.editingTagData?.title)
        editor.readMetadata(uri)
        assertEquals(1, reads.size)
        editor.readMetadata("content://other/file")
        assertEquals(2, reads.size)
    }

    @Test
    fun playbackAndManualOffsetShareOneDraftUntilLyricsOrSongChange() = runBlocking {
        val raw = "[00:01.00]A\n[00:06.00]B"
        load = { AudioTagData(lyrics = raw) }
        editor.readMetadata(uri)
        awaitLyricsField(visible = true)
        val playback = requireNotNull(editor.lyricsAudition(fromSheet = false))
        playback.start()
        assertTrue(playback.confirm(requireNotNull(playback.lyrics.withOffset(-1_500L))))
        playback.close()
        assertTrue(editor.uiState.value.editingTagData!!.lyrics!!.startsWith("[00:00.000]"))
        editor.updateTag { copy(title = "New title") }
        val sheet = requireNotNull(editor.lyricsAudition(fromSheet = true))
        assertEquals(-1_500L, sheet.manualOffset)
        assertTrue(sheet.confirm(requireNotNull(sheet.lyrics.withOffset(200L))))
        assertEquals("[00:01.200]A\n[00:06.200]B", editor.uiState.value.editingTagData?.lyrics)
        assertEquals(raw, editor.uiState.value.originalTagData?.lyrics)

        val again = requireNotNull(editor.lyricsAudition(fromSheet = false))
        assertEquals(200L, again.lyrics.offsetMs)
        assertTrue(again.confirm(requireNotNull(again.lyrics.withOffset(0L))))
        assertEquals(raw, editor.uiState.value.editingTagData?.lyrics)
        assertTrue(again.confirm(requireNotNull(again.lyrics.withOffset(100L))))
        editor.updateTag { copy(lyrics = "[00:03.00]C") }
        assertFalse(again.confirm(requireNotNull(again.lyrics.withOffset(0L))))
        val replacement = requireNotNull(editor.lyricsAudition(fromSheet = true))
        assertEquals(0L, replacement.manualOffset)
        assertTrue(replacement.confirm(requireNotNull(replacement.lyrics.withOffset(300L))))
        load = { AudioTagData(lyrics = replacement.lyrics.text) }
        editor.readMetadata("content://other/file")
        assertFalse(replacement.confirm(requireNotNull(replacement.lyrics.withOffset(0L))))
        assertEquals(0L, requireNotNull(editor.lyricsAudition(fromSheet = true)).manualOffset)
    }

    @Test
    fun hiddenLyricsKeepTheDraftReadableButRejectNewAndPendingOffsetEdits() = runBlocking {
        val raw = "[00:01.00]A"
        load = { AudioTagData(lyrics = raw) }
        editor.readMetadata(uri)
        awaitLyricsField(visible = true)
        val pending = requireNotNull(editor.lyricsAudition(fromSheet = false))
        pending.start()
        val proposal = requireNotNull(pending.lyrics.withOffset(100L))
        try {
            fields.setEnabled("lyrics", false)
            awaitLyricsField(visible = false)
            assertNull(editor.lyricsAudition(fromSheet = false))
            assertNull(editor.lyricsAudition(fromSheet = true))
            assertFalse(pending.confirm(proposal))
            assertEquals(raw, editor.uiState.value.editingTagData?.lyrics)
            assertFalse(editor.uiState.value.isEditing)
        } finally {
            fields.setEnabled("lyrics", true)
        }
        awaitLyricsField(visible = true)
        val sheet = requireNotNull(editor.lyricsAudition(fromSheet = true))
        assertTrue(sheet.confirm(proposal))
        assertEquals("[00:01.100]A", editor.uiState.value.editingTagData?.lyrics)
    }

    @Test
    fun savingRejectsNewAndPendingOffsetEditsEvenAfterTheSaveResultIsConsumed() = runBlocking {
        val original = AudioTagData(title = "Original", lyrics = "[00:02.00]A")
        val result = CompletableDeferred<AudioTagWriteResult>()
        var writing = false
        load = { original }
        save = {
            writing = true
            result.await()
        }
        editor.readMetadata(uri)
        awaitLyricsField(visible = true)
        editor.updateTag { copy(title = "Draft") }
        val pending = requireNotNull(editor.lyricsAudition(fromSheet = false))
        val proposal = requireNotNull(pending.lyrics.withOffset(300L))
        editor.saveMetadata()
        awaitEditor { writing }
        assertTrue(editor.uiState.value.isSaving)
        assertNull(editor.lyricsAudition(fromSheet = true))
        assertNull(editor.lyricsAudition(fromSheet = false))
        assertFalse(pending.confirm(proposal))
        result.complete(AudioTagWriteResult.Success(original.copy(title = "Draft")))
        awaitEditor { !editor.uiState.value.isSaving }
        assertEquals(true, editor.uiState.value.saveSuccess)
        assertNull(editor.lyricsAudition(fromSheet = false))
        editor.clearSaveStatus()
        assertFalse(pending.confirm(proposal))
        assertEquals(original.lyrics, editor.uiState.value.editingTagData?.lyrics)
        assertFalse(editor.uiState.value.isEditing)
    }

    @Test
    fun failedSaveAllowsFreshOffsetEditsUntilTheEditorIsCleared() = runBlocking {
        load = { AudioTagData(lyrics = "[00:02.00]A") }
        save = { AudioTagWriteResult.Failed(IOException("Unavailable")) }
        editor.readMetadata(uri)
        awaitLyricsField(visible = true)
        editor.updateTag { copy(title = "Draft") }
        editor.saveMetadata()
        awaitEditor { !editor.uiState.value.isSaving }
        assertEquals(false, editor.uiState.value.saveSuccess)
        val fresh = requireNotNull(editor.lyricsAudition(fromSheet = true))
        assertTrue(fresh.confirm(requireNotNull(fresh.lyrics.withOffset(200L))))
        editor.viewModelScope.cancel()
        assertFalse(fresh.confirm(requireNotNull(fresh.lyrics.withOffset(300L))))
        assertEquals("[00:02.200]A", editor.uiState.value.editingTagData?.lyrics)
    }

    private fun awaitLyricsField(visible: Boolean) = awaitEditor { editor.editorFields.value.canEditLyrics == visible }

    private fun awaitEditor(ready: () -> Boolean) {
        val deadline = System.nanoTime() + 5_000_000_000L
        while (!ready()) {
            check(System.nanoTime() < deadline) { "Editor state did not settle" }
            shadowOf(Looper.getMainLooper()).idle()
            Thread.yield()
        }
    }

    @Test
    fun failedFirstReadCanBeRetried() {
        load = { throw IOException("Unavailable") }
        editor.readMetadata(uri)
        assertTrue(editor.uiState.value.readFailed)
        load = { AudioTagData(title = "Recovered") }
        editor.readMetadata(uri)
        assertEquals(2, reads.size)
        assertFalse(editor.uiState.value.readFailed)
        assertEquals("Recovered", editor.uiState.value.editingTagData?.title)
    }

    @Test
    fun recreatedEditorRestoresChangedTextWithoutOverwritingOtherTagsOrCopyingPictures() {
        load = { AudioTagData(title = "Original", artist = "A", discNumber = 2) }
        editor.readMetadata(uri)
        editor.updateTag { copy(title = "Edited", lyrics = "New lyrics", discNumber = null) }
        val draft = editor.uiState.value.saveTextDraft()
        assertEquals(setOf("uri", "title", "lyrics", "disc_number"), draft.keySet())
        assertNull(draft.restoreTextDraft("content://other", AudioTagData()))
        editor.viewModelScope.cancel()
        createEditor(SavedStateHandle(mapOf("textDraft" to draft)))
        load = { AudioTagData(title = "Original", artist = "B", discNumber = 2) }
        editor.readMetadata(uri)
        val state = editor.uiState.value
        assertTrue(state.isEditing)
        assertEquals("Original", state.originalTagData?.title)
        assertEquals("Edited", state.editingTagData?.title)
        assertEquals("New lyrics", state.editingTagData?.lyrics)
        assertEquals("B", state.editingTagData?.artist)
        assertNull(state.editingTagData?.discNumber)
    }

    @Test
    fun recreatedDraftMergesCustomChangesIntoFreshTagsAndIgnoresBlankEdits() {
        val source = AudioTagData(customFields = listOf(
            CustomTagField("keep", "original"), CustomTagField("change", "old"), CustomTagField("REMOVE", "old"),
        ))
        load = { source }
        editor.readMetadata(uri)
        editor.updateTag { copy(comment = " ") }
        editor.updateCustomFieldValue("empty", "")
        assertTrue(editor.uiState.value.saveTextDraft().isEmpty)
        editor.updateCustomFieldValue("change", "new")
        editor.removeCustomFieldValue("remove")
        editor.updateCustomFieldValue("add", "added")
        val draft = editor.uiState.value.saveTextDraft()
        assertNull(draft.restoreTextDraft("content://another", source))
        editor.viewModelScope.cancel()
        createEditor(SavedStateHandle(mapOf("textDraft" to draft)))
        val fresh = source.copy(comment = "from file", customFields = listOf(
            CustomTagField("KEEP", "fresh"), CustomTagField("Change", "old"), CustomTagField("REMOVE", "old"),
            CustomTagField("EMPTY", "later"),
        ))
        load = { fresh }
        editor.readMetadata(uri)
        assertEquals(fresh, editor.uiState.value.originalTagData)
        assertEquals(fresh.copy(customFields = listOf(
            CustomTagField("KEEP", "fresh"), CustomTagField("CHANGE", "new"),
            CustomTagField("EMPTY", "later"), CustomTagField("ADD", "added"),
        )), editor.uiState.value.editingTagData)
    }

    @Before
    fun setUp() = createEditor(SavedStateHandle())

    private fun createEditor(handle: SavedStateHandle) {
        val context = RuntimeEnvironment.getApplication()
        val settings = stub<SettingsRepository> { emptyFlow<Nothing>() }
        val library = stub<SongLibraryRepository> { name ->
            check(name == "getSongByUri" || name == "synchronizeSavedTags")
            song
        }
        val log = stub<AppLogRepository> { name -> check(name == "logException" || name == "log") }
        val tags = object : AudioTagRepository {
            override suspend fun read(uri: String, options: AudioTagReadOptions): AudioTagData {
                reads += options
                return load()
            }

            override suspend fun write(
                uri: String, mutation: AudioTagMutation, readBackPictures: Boolean,
            ): AudioTagWriteResult = save()
        }
        fields = EditFieldConfigRepository(context)
        editor = EditMetadataViewModel(
            songLibraryRepository = library,
            readAudioTagsUseCase = ReadAudioTagsUseCase(tags),
            saveAudioTagsUseCase = SaveAudioTagsUseCase(library, tags, log),
            settingsRepository = settings,
            replayGainScanner = ReplayGainScanner(context),
            appLogRepository = log,
            editFieldConfigRepository = fields,
            calls = OkHttpClient(),
            readings = { _, _, _ -> emptyList() },
            savedStateHandle = handle,
        )
    }

    @After
    fun tearDown() = editor.viewModelScope.cancel()

    private inline fun <reified T> stub(crossinline call: (String) -> Any?): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
            call(method.name)
        } as T
}
