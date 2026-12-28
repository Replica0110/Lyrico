package com.lonx.lyrico.ui.screens.playback

import android.app.Application
import android.os.Looper
import androidx.lifecycle.viewModelScope
import com.lonx.audiotag.model.AudioTagData
import com.lonx.lyrico.data.db.entity.SongEntity
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.song.library.SongLibraryRepository
import com.lonx.lyrico.platform.audio.PlaybackGain
import com.lonx.lyrico.platform.player.ExternalPlayerLauncher
import com.lonx.lyrico.ui.playback.PreviewSong
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flowOf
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
import java.io.IOException
import java.lang.reflect.Proxy
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, manifest = Config.NONE)
class MusicPreviewViewModelTest {
    private val song = PreviewSong("content://media/audio/12", "Title", "Artist", "Album", 6_000, null)
    private val queries = mutableListOf<String>()
    private val settings = stub<SettingsRepository> { method, _ ->
        check(method == "getDefaultPlayerComponent")
        flowOf(null)
    }
    private val gainQueries = mutableListOf<String>()
    private val library = stub<SongLibraryRepository> { method, args ->
        if (method == "getSongByUri") {
            gainQueries += args.first() as String
            if (gainQueries.last() != song.uri) throw IOException("Unavailable")
            return@stub SongEntity(folderId = 1, mediaId = 12, filePath = "", fileName = "song.mp3",
                replayGainTrackGain = "-6.00 dB", replayGainAlbumGain = "-2.00 dB")
        }
        check(method == "getLyrics")
        queries += args.first() as String
        if (queries.last() != song.uri) throw IOException("Unavailable")
        "[00:00.00]Library"
    }
    private val model = MusicPreviewViewModel(library, ExternalPlayerLauncher(settings), settings)

    @Test
    fun editorUsesUnsavedValuesAndClearingDoesNotRestoreGainFromTheLibrary() {
        val draft = PlaybackGain(AudioTagData(replayGainTrackGain = "+6 dB", replayGainTrackPeak = "0.25"))
        show(song.copy(draftLyrics = "", gain = draft))
        assertEquals(6.0, model.song!!.gain!!.track!!.appliedDb, 0.0)
        assertNull(model.song!!.gain!!.album)
        show(song.copy(draftLyrics = "", gain = PlaybackGain(AudioTagData())))
        assertNull(model.song!!.gain)
        assertTrue(gainQueries.isEmpty())
        show(song)
        assertEquals(listOf(song.uri), gainQueries)
        assertEquals(-6.0, model.song!!.gain!!.track!!.appliedDb, 0.0)
        assertEquals(-2.0, model.song!!.gain!!.album!!.appliedDb, 0.0)
        show(song.copy(uri = "content://media/audio/13", draftLyrics = "Draft"))
        assertNull(model.song!!.gain)
        assertFalse(model.lyricsFailed)
        assertEquals("content://media/audio/13", model.song!!.uri)
    }

    @Test
    fun libraryUsesStoredTextAndEditorUsesDraftEvenIfCleared() {
        show(song)
        assertEquals("Library", model.timeline!!.lines.single().text)
        show(song.copy(draftLyrics = "[00:00.00]Draft"))
        assertEquals("Draft", model.timeline!!.lines.single().text)
        show(song.copy(draftLyrics = ""))
        assertTrue(model.timeline!!.plainText(true, true).isEmpty())
        assertEquals(listOf(song.uri), queries)
        model.dismiss()
        assertNull(model.timeline)
        assertNull(model.song)
    }

    @Test
    fun lyricFailureKeepsTheTrackAvailableAndDoesNotContaminateTheNextPreview() {
        val second = song.copy(uri = "content://media/audio/13")
        show(second)
        assertEquals(second, model.song)
        assertTrue(model.lyricsFailed)
        show(song)
        assertFalse(model.lyricsFailed)
        assertEquals("Library", model.timeline!!.lines.single().text)
    }

    private fun show(request: PreviewSong) {
        model.play(RuntimeEnvironment.getApplication(), request) { error(it) }
        val start = System.nanoTime()
        while (model.timeline == null && !model.lyricsFailed) {
            check(System.nanoTime() - start < TimeUnit.SECONDS.toNanos(5))
            shadowOf(Looper.getMainLooper()).idle()
            Thread.yield()
        }
    }

    @After
    fun close() = model.viewModelScope.cancel()

    private inline fun <reified T> stub(crossinline call: (String, Array<out Any?>) -> Any?): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, args ->
            call(method.name, args.orEmpty())
        } as T
}
