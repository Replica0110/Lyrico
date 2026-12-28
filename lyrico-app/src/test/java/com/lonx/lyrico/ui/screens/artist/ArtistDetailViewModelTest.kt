package com.lonx.lyrico.ui.screens.artist

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Looper
import android.provider.MediaStore
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.lonx.audiotag.model.AudioTagData
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.db.entity.ArtistEntity
import com.lonx.lyrico.data.settings.ArtistPosterSettings
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.tag.AudioTagMutation
import com.lonx.lyrico.data.song.tag.AudioTagReadOptions
import com.lonx.lyrico.data.song.tag.AudioTagRepository
import com.lonx.lyrico.domain.song.usecase.SaveAudioTagsUseCase
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.TopMessageState
import com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterAddHost
import com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterTarget
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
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
import org.robolectric.annotation.GraphicsMode
import java.lang.reflect.Proxy
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ArtistDetailViewModelTest {
    private val application = RuntimeEnvironment.getApplication()
    private val posterSettings = MutableStateFlow<ArtistPosterSettings?>(null)
    private val songs = MutableStateFlow(emptyList<SongListRow>())
    private val readUris = mutableListOf<String>()
    private val model = ArtistDetailViewModel(
        libraryIndexRepository = stub { method ->
            if (method == "observeSongsByArtistId") songs else emptyFlow<Nothing>()
        },
        artistId = 1,
        audioTagRepository = object : AudioTagRepository {
            override suspend fun read(uri: String, options: AudioTagReadOptions): AudioTagData {
                readUris += uri
                return AudioTagData()
            }

            override suspend fun write(uri: String, mutation: AudioTagMutation, readBackPictures: Boolean) =
                error("Cover-only tracks must not be modified")
        },
        saveAudioTagsUseCase = SaveAudioTagsUseCase(stub(), stub(), stub()),
        settingsRepository = stub { if (it == "getArtistPosterSettings") posterSettings else emptyFlow<Nothing>() },
        application = application,
    )

    @Test
    @Config(qualifiers = "w360dp-h800dp-mdpi")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun posterDestinationsUseTheSelectedArtistWithoutWaitingForTrackDetails() {
        val selected = ArtistEntity(id = 1, name = "Artist", normalizedName = "artist", songCount = 1)
        val savedFolder = ArtistPosterSettings("content://posters", 1L)
        for (engine in listOf(UiEngine.MIUIX, UiEngine.SALT)) {
            for (target in ArtistPosterTarget.entries) {
                posterSettings.value = savedFolder
                var open by mutableStateOf(true)
                val messages = TopMessageState()
                withDialogs(engine, UiAppearanceSettings(miuixGlass = true), content = {
                    CompositionLocalProvider(LocalTopMessages provides messages) {
                        ArtistPosterAddHost(model, selected, show = open, onDismissRequest = { open = false })
                    }
                }) {
                    assertNull(model.artist.value)
                    assertNull(model.tracks.value)
                    assertTrue(activity.getString(R.string.artist_poster_save_folder_summary) in texts())
                    val label = activity.getString(when (target) {
                        ArtistPosterTarget.EmbedIntoSongs -> R.string.label_artist_poster_embed_to_songs
                        ArtistPosterTarget.SaveToFolder -> R.string.label_artist_poster_add_to_folder
                    })
                    if (engine == UiEngine.MIUIX) hold(label) {} else click(label)
                    frames()
                    assertFalse(open)
                    assertEquals(MediaStore.ACTION_PICK_IMAGES, shadowOf(activity).nextStartedActivityForResult.intent.action)
                }
            }
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-mdpi")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun folderSelectionWaitsForSettingsButDoesNotRequireSongs() {
        val artist = ArtistEntity(id = 1, name = "Artist", normalizedName = "artist", songCount = 0)
        var open by mutableStateOf(true)
        val messages = TopMessageState()
        withDialogs(UiEngine.MIUIX, UiAppearanceSettings(miuixGlass = true), content = {
            CompositionLocalProvider(LocalTopMessages provides messages) {
                ArtistPosterAddHost(model, artist, show = open, onDismissRequest = { open = false })
            }
        }) {
            val save = activity.getString(R.string.label_artist_poster_add_to_folder)
            hold(save) {}
            frames()
            assertTrue(open)
            assertNull(shadowOf(activity).nextStartedActivityForResult)
            posterSettings.value = ArtistPosterSettings(null, 1L)
            frames()
            hold(activity.getString(R.string.label_artist_poster_embed_to_songs)) {}
            frames()
            assertTrue(open)
            hold(save) {}
            frames()
            assertFalse(open)
            assertEquals(Intent.ACTION_OPEN_DOCUMENT_TREE, shadowOf(activity).nextStartedActivityForResult.intent.action)
        }
    }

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

    @Test
    fun secondEmbedUsesCurrentSongsAfterTheDetailSubscriptionStops() {
        fun track(id: Long) = SongListRow(
            id = id, folderId = 1, mediaId = id, source = "MEDIA_STORE", uri = "content://music/$id",
            filePath = "/Music/$id.m4a", fileName = "$id.m4a", fileSize = 1, fileExtension = "m4a",
            title = "Track $id", artist = "Artist", albumArtist = null, album = null,
            discNumber = null, trackerNumber = null, genre = null, date = null,
            durationMilliseconds = 0, bitrate = 0, sampleRate = 0, channels = 0,
            fileLastModified = 0, fileAdded = 0, titleGroupKey = "#", artistGroupKey = "A", albumGroupKey = "#",
        )
        fun embed() {
            val image = Uri.parse("content://images/poster")
            shadowOf(application.contentResolver).registerInputStream(image, byteArrayOf(1).inputStream())
            model.addArtistPoster("Artist", ArtistPosterTarget.EmbedIntoSongs, image)
            awaitUntil { !model.artistPosterEmbedState.value.isRunning }
            assertEquals(songs.value.map { it.uri }, readUris)
            assertEquals(songs.value.size, model.artistPosterEmbedState.value.total)
            readUris.clear()
            model.clearArtistPosterStatus()
        }

        songs.value = listOf(track(1), track(2))
        embed()
        shadowOf(Looper.getMainLooper()).idleFor(6, TimeUnit.SECONDS)
        awaitUntil { songs.subscriptionCount.value == 0 }
        songs.value = listOf(track(1), track(3))
        embed()
    }

    private fun assertResult(message: Int) {
        awaitUntil { !model.artistPosterEmbedState.value.isRunning }
        assertEquals(ArtistPosterEmbedUiState(message = application.getString(message)), model.artistPosterEmbedState.value)
    }

    private fun awaitUntil(condition: () -> Boolean) {
        val start = System.nanoTime()
        while (!condition()) {
            check(System.nanoTime() - start < TimeUnit.SECONDS.toNanos(5))
            shadowOf(Looper.getMainLooper()).idle()
            Thread.yield()
        }
    }

    @After
    fun close() = model.viewModelScope.cancel()

    private inline fun <reified T> stub(crossinline call: (String) -> Any = { error(it) }): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
            call(method.name)
        } as T
}
