package com.lonx.lyrico.ui.screens.artist

import android.app.Application
import android.net.Uri
import android.os.Looper
import androidx.lifecycle.viewModelScope
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.domain.song.usecase.SaveAudioTagsUseCase
import com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterTarget
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertEquals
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
@Config(sdk = [35], application = Application::class)
class ArtistDetailViewModelTest {
    private val application = RuntimeEnvironment.getApplication()
    private val model = ArtistDetailViewModel(
        libraryIndexRepository = stub { method ->
            if (method == "observeSongsByArtistId") flowOf(emptyList<SongListRow>()) else emptyFlow<Nothing>()
        },
        artistId = 1,
        audioTagRepository = stub(),
        saveAudioTagsUseCase = SaveAudioTagsUseCase(stub(), stub(), stub()),
        settingsRepository = stub { emptyFlow<Nothing>() },
        application = application,
    )

    @Test
    fun readingImageBlocksAnotherSelectionUntilFailureAndRetryHandlesEmptyTracks() {
        val empty = Uri.parse("content://images/empty")
        val next = Uri.parse("content://images/next")
        val image = byteArrayOf(1).inputStream()
        val resolver = shadowOf(application.contentResolver)
        resolver.registerInputStream(empty, byteArrayOf().inputStream())
        resolver.registerInputStream(next, image)

        model.addArtistPoster("Artist", ArtistPosterTarget.EmbedIntoSongs, empty)
        assertTrue(model.artistPosterEmbedState.value.isRunning)
        model.addArtistPoster("Artist", ArtistPosterTarget.EmbedIntoSongs, next)
        assertResult(R.string.msg_read_artist_image_failed)
        assertEquals(1, image.available())

        model.addArtistPoster("Artist", ArtistPosterTarget.EmbedIntoSongs, next)
        assertResult(R.string.empty_songs_title)
        assertEquals(0, image.available())
    }

    private fun assertResult(message: Int) {
        val start = System.nanoTime()
        while (model.artistPosterEmbedState.value.isRunning) {
            check(System.nanoTime() - start < TimeUnit.SECONDS.toNanos(5))
            shadowOf(Looper.getMainLooper()).idle()
            Thread.yield()
        }
        assertEquals(ArtistPosterEmbedUiState(message = application.getString(message)), model.artistPosterEmbedState.value)
    }

    @After
    fun close() = model.viewModelScope.cancel()

    private inline fun <reified T> stub(crossinline call: (String) -> Any = { error(it) }): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
            call(method.name)
        } as T
}
