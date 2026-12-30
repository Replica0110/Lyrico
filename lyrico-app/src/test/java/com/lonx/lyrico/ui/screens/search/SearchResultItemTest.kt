package com.lonx.lyrico.ui.screens.search

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.artwork.ArtworkDimensionsReader
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.search.SongSearchResult
import com.lonx.lyrico.ui.components.dialog.withDialogs
import okhttp3.Call
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SearchResultItemTest {
    @Test
    fun miuixResults() = checkResults(UiEngine.MIUIX)

    @Test
    fun saltResults() = checkResults(UiEngine.SALT)

    private fun checkResults(engine: UiEngine) {
        val app = koinApplication {
            modules(module {
                single { ArtworkDimensionsReader(Call.Factory { error("Unexpected artwork request") }) }
            })
        }
        val composer = "Dan Smyers, Jason Boyd, Jessie Jo Dillon, Jordan Reynolds"
        val comment = "A long comment that should stay in the song details. ".repeat(3)
        val song = SongSearchResult(
            id = "1", pluginId = "apple", pluginName = "Apple Music", title = "10,000 Hours",
            artist = "Dan + Shay/Justin Bieber", album = "10,000 Hours - Single",
            date = "2019-10-04", duration = 167_000, trackNumber = "11",
            fields = mapOf(
                "disc_number" to "1", "composer" to composer, "lyricist" to "Lyricist name", "comment" to comment,
            ),
        )
        var lyrics by mutableStateOf(false)
        var result by mutableStateOf(song)
        var selected: SongSearchResult? = null
        try {
            withDialogs(engine, content = {
                KoinIsolatedContext(app) {
                    CompositionLocalProvider(LocalDensity provides Density(1f, fontScale = 1.35f)) {
                        Box(Modifier.width(296.dp)) {
                            SearchResultItem(result, showCover = !lyrics) {
                                selected = result
                            }
                        }
                    }
                }
            }) {
                fun bounds(text: String) = findLabel(text).boundsInRoot
                fun checkMetadataOrder() {
                    val artist = bounds(song.artist)
                    val duration = bounds("2:47")
                    val album = bounds(song.album)
                    val date = bounds(song.date)
                    val track = activity.getString(R.string.search_result_track_of_disc, "11", "1")
                    assertTrue(artist.right < duration.left)
                    assertEquals(artist.center.y, duration.center.y, 1f)
                    assertTrue(artist.bottom <= album.top)
                    assertTrue(album.bottom <= date.top)
                    assertEquals(album.left, date.left, 1f)
                    assertEquals(1, texts().count { it == song.date })
                    assertFalse(date.overlaps(bounds(track)))
                    assertFalse(texts().any { composer in it || "Lyricist name" in it || comment in it })
                }
                checkMetadataOrder()
                click(song.album)
                assertEquals(song, selected)

                result = song.copy(pluginName = "A very long music source name")
                frames()
                assertTrue(bounds(song.title).width > 0f)
                assertFalse(bounds(song.title).overlaps(bounds(result.pluginName)))

                lyrics = true
                frames()
                checkMetadataOrder()

                result = song.copy(trackNumber = "", fields = mapOf("track_number" to "11", "disc_number" to "1"))
                frames()
                checkMetadataOrder()

                result = song.copy(trackNumber = "")
                frames()
                assertTrue(activity.getString(
                    R.string.search_field_preview, activity.getString(R.string.label_disc_number), "1",
                ) in texts())

                result = song.copy(fields = emptyMap())
                frames()
                assertTrue(activity.getString(
                    R.string.search_field_preview, activity.getString(R.string.label_track_number), "11",
                ) in texts())

                result = song.copy(
                    pluginName = "", duration = 0, artist = "", date = "", trackNumber = "", fields = emptyMap(),
                )
                for (lyricsOnly in listOf(true, false)) {
                    lyrics = lyricsOnly
                    frames()
                    assertEquals(setOf(song.title, song.pluginId, song.album), texts().toSet())
                }
            }
        } finally {
            app.close()
        }
    }
}
