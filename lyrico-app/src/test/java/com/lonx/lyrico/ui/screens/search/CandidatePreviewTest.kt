package com.lonx.lyrico.ui.screens.search

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.LyricsPayloadType
import com.lonx.lyrico.data.lyrics.LyricsReadingProvider
import com.lonx.lyrico.data.lyrics.LyricsRenderConfig
import com.lonx.lyrico.data.lyrics.LyricsResult
import com.lonx.lyrico.data.metadata.MetadataFieldTarget
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.search.SongSearchResult
import com.lonx.lyrico.data.text.ConversionMode
import com.lonx.lyrico.ui.components.dialog.DialogTestHost
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.TopMessageState
import com.lonx.lyrico.ui.playback.LyricsAudition
import com.lonx.lyrico.ui.screens.playback.CandidateSource
import com.lonx.lyrico.ui.screens.playback.PlaybackColors
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CandidatePreviewTest {
    private val readings = LyricsReadingProvider { _, _, _ -> error("Unexpected annotation") }
    private val original = LyricsRenderConfig(LyricsFormat.PLAIN_LRC, true, removeEmptyLines = false)
    private val simplified = original.copy(conversionMode = ConversionMode.TRADITIONAL_TO_SIMPLIFIED)
    private val raw = "[00:01.00]音樂"
    private val song = SongSearchResult("1", "a", "A", fields = mapOf("lyrics" to raw))

    private fun LyricsAudition.Candidate.adjust(offset: Long) {
        val result = runBlocking { requireNotNull(lyrics.withOffset(offset)) }
        assertTrue(confirm(result))
    }

    private fun DialogTestHost.waitFor(done: () -> Boolean) {
        val deadline = System.nanoTime() + 5_000_000_000L
        do {
            frames(1)
            check(System.nanoTime() < deadline)
        } while (!done())
    }

    @Test
    fun mainSearchAppliesTheConfirmedOffsetOnceAfterEachConfigChange() {
        val details = CandidatePreview()
        details.open(song)
        val session = details.prepareAudition(song, raw, original, emptyList())
        session.start()
        session.adjust(300L)
        session.close()
        var config by mutableStateOf(original)
        val observed = mutableListOf<LyricsUiState>()
        withDialogs(UiEngine.MIUIX, content = {
            val preview = details.preview(LyricsUiState(song = song), config, readings)
            SideEffect { observed.add(preview) }
        }) {
            fun change(next: LyricsRenderConfig, expected: String) {
                observed.clear()
                config = next
                waitFor { observed.lastOrNull()?.isLoading == false }
                assertTrue(observed.first().isLoading)
                assertNull(observed.first().content)
                assertEquals(listOf(expected), observed.mapNotNull { it.content }.distinct())
                val applied = song.applySelection(setOf(MetadataFieldTarget.LYRICS), observed.last())
                assertEquals(expected, applied?.lyrics)
            }
            change(simplified, "[00:01.300]音乐")
            change(original, "[00:01.300]音樂")
            val reopened = details.prepareAudition(song, requireNotNull(observed.last().content), config, emptyList())
            assertNull(reopened.choices)
            reopened.start()
            reopened.adjust(100L)
            assertEquals("[00:01.100]音樂", reopened.lyrics.text)
        }
    }

    @Test
    fun lateSourceJoinsThePlayingListAndEachSourceKeepsItsOffsetAfterRerendering() {
        val sources = listOf(SearchSourceUiModel("a", "A"), SearchSourceUiModel("b", "B"))
        val first = song.copy(pluginId = "b", pluginName = "B")
        fun candidate(track: SongSearchResult, text: String) = LyricsSearchCandidateUi(
            track, LyricsResult(
                emptyMap(), emptyList(), null, null, payloadType = LyricsPayloadType.RAW_PLAIN_LRC,
                rawPlainLrc = text,
            ),
        )
        val late = candidate(song, "[00:02.00]臺灣")
        var state by mutableStateOf(
            LyricsSearchUiState(availableSources = sources, results = mapOf("b" to listOf(candidate(first, raw))))
        )
        val details = CandidatePreview()
        details.open(first)
        val session = details.prepareAudition(first, raw, original, sources, listOf(first))
        session.start()
        session.adjust(300L)
        var config by mutableStateOf(original)
        var preview = LyricsUiState()
        val messages = TopMessageState()
        withDialogs(UiEngine.SALT, content = {
            fun lookup(track: SongSearchResult) = state.results.getValue(track.pluginId).single()
            val selected = lookup(session.selected)
            val value = details.preview(LyricsUiState(selected.song, selected.lyrics), config, readings)
            SideEffect { preview = value }
            CandidateChoicesEffect(details.session, state, sourceId = null)
            CompositionLocalProvider(LocalTopMessages provides messages) {
                CandidateSwitchEffect(details.session, { lookup(it) }, config, null, readings)
                CandidateSource(session, "", TextStyle.Default, PlaybackColors(Color.White, Color.Black, Color.Gray), false)
            }
        }) {
            state = state.copy(results = state.results + ("a" to listOf(late)))
            waitFor { "2 / 2" in texts() }
            assertEquals(listOf(song, first), session.choices)
            assertEquals(first, session.selected)
            session.select(song)
            waitFor { session.pending == null }
            assertEquals(song, session.selected)
            session.adjust(-200L)
            session.close()
            config = simplified
            waitFor { preview.song == song && !preview.isLoading }
            assertEquals("[00:01.800]台湾", preview.content)
            val reopened = details.prepareAudition(
                song, requireNotNull(preview.content), config, sources, listOf(song, first),
            )
            assertSame(session, reopened)
            reopened.start()
            reopened.select(first)
            waitFor { reopened.pending == null }
            assertEquals("[00:01.300]音乐", reopened.lyrics.text)
            assertEquals(-200L, reopened.offsetFor(song))
        }
    }
}
