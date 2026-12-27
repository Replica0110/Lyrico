package com.lonx.lyrico.ui.screens.search

import android.app.Application
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.LyricsReadingProvider
import com.lonx.lyrico.data.lyrics.LyricsRenderConfig
import com.lonx.lyrico.data.metadata.MetadataFieldTarget
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.search.SongSearchResult
import com.lonx.lyrico.data.text.ConversionMode
import com.lonx.lyrico.ui.components.dialog.withDialogs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LyricsUiStateTest {
    @Test
    fun changingCandidateOrConfigImmediatelyInvalidatesThePreviousResult() {
        val song = SongSearchResult(
            id = "1", pluginId = "source", pluginName = "Source", fields = mapOf("lyrics" to "[00:01.00]音樂"),
        )
        var input by mutableStateOf(LyricsUiState(song = song))
        var config by mutableStateOf(
            LyricsRenderConfig(format = LyricsFormat.PLAIN_LRC, showRomanization = true, removeEmptyLines = false)
        )
        val readings = LyricsReadingProvider { _, _, _ -> error("Unexpected dictionary access") }
        val observed = mutableListOf<LyricsUiState>()
        withDialogs(UiEngine.MIUIX, content = {
            val preview = rememberLyricsPreview(input, config, readings)
            SideEffect { observed.add(preview) }
        }) {
            fun checkPreview(expected: String) {
                val deadline = System.nanoTime() + 5_000_000_000L
                do {
                    frames(1)
                    check(System.nanoTime() < deadline)
                } while (observed.last().isLoading)
                val first = observed.first()
                assertTrue(first.isLoading)
                assertNull(first.content)
                assertNull(requireNotNull(input.song).applySelection(setOf(MetadataFieldTarget.LYRICS), first))
                assertEquals(expected, observed.last().content)
                observed.clear()
            }

            checkPreview("[00:01.00]音樂")
            config = config.copy(conversionMode = ConversionMode.TRADITIONAL_TO_SIMPLIFIED)
            checkPreview("[00:01.000]音乐")
            input = LyricsUiState(song = song.copy(id = "2", fields = mapOf("lyrics" to "[00:01.00]臺灣")))
            checkPreview("[00:01.000]台湾")
        }
    }
}
