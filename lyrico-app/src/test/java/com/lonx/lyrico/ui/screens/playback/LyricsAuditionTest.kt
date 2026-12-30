package com.lonx.lyrico.ui.screens.playback

import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.LyricsRenderConfig
import com.lonx.lyrico.data.metadata.MetadataFieldTarget
import com.lonx.lyrico.data.settings.PlaybackLyricsStyle
import com.lonx.lyrico.data.song.search.SongSearchResult
import com.lonx.lyrico.domain.lyrics.LyricsPreviewTimeline
import com.lonx.lyrico.ui.playback.LyricsAudition
import com.lonx.lyrico.ui.playback.LyricsPreviewSnapshot
import com.lonx.lyrico.ui.screens.search.CandidatePreview
import com.lonx.lyrico.ui.screens.search.LyricsUiState
import com.lonx.lyrico.ui.screens.search.SearchSourceUiModel
import com.lonx.lyrico.ui.screens.search.applySelection
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsAuditionTest {
    private val raw = "[offset:+200]\n[00:02.00]Alpha\n[00:05.00]Beta"
    private val first = SongSearchResult("1", "a", "A", title = "First")
    private val second = first.copy(pluginId = "b", pluginName = "B", title = "Second")
    private val third = first.copy(id = "2", title = "Third")

    @Test
    fun playbackAndSeekUseInverseTimesWithoutDoublingSourceOffset() = runBlocking {
        val timeline = LyricsPreviewTimeline.parse(raw)
        assertEquals(1_800L, timeline.lines.first().startMs)
        for (delta in listOf(300L, -500L, 0L)) {
            val actual = requireNotNull(LyricsPreviewSnapshot(raw).withOffset(delta))
            val time = audioPosition(timeline.lines.first().startMs, delta)
            assertEquals(time, actual.timeline!!.lines.first().startMs)
            assertEquals(0, timeline.lineIndex(lyricPosition(time, delta)))
            assertEquals(-1, timeline.lineIndex(lyricPosition(time - 1, delta)))
        }
        assertEquals(-300L, lyricPosition(0L, 300L))
        assertEquals(100L, audioPosition(-200L, 300L))
        assertEquals(0L, audioPosition(100L, -300L))
    }

    @Test
    fun ttmlConfirmationPreservesRubyAndBothSideTracksOnTheAuditionTimeline() = runBlocking {
        val source = """
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:tts="http://www.w3.org/ns/ttml#styling"
                xmlns:ttm="http://www.w3.org/ns/ttml#metadata"><body><div>
              <p begin="1s" end="4s"><span tts:ruby="container">
                <span tts:ruby="base">空</span>
                <span tts:ruby="text" begin="1.1s" end="1.6s">そら</span>
              </span><span ttm:role="x-roman">sora</span><span ttm:role="x-translation">天空</span></p>
            </div></body></tt>
        """.trimIndent()
        val result = requireNotNull(LyricsPreviewSnapshot(source).withOffset(250L))
        val line = result.timeline!!.lines.single()
        assertEquals(1_250L, line.startMs)
        assertEquals(1_350L, line.ruby.single().startMs)
        assertEquals(listOf("sora", "天空"), line.details.map { it.text })
        assertEquals(line, LyricsPreviewTimeline.parse(result.text).lines.single())
        assertEquals(source, result.withOffset(0L)?.text)
    }

    @Test
    fun replayKeepsTheChosenLineAcrossLeadInAndClearsOnScrub() {
        val replay = LyricReplay()
        val timeline = LyricsPreviewTimeline.parse(raw)
        assertEquals(3_600L, replay.target(timeline, 5_200L, 300L, 0))
        assertEquals(3_700L, replay.target(timeline, 3_600L, 400L, 1_000L))
        val exact = LyricsPreviewTimeline.parse("[00:01.300]Alpha\n[00:04.300]Beta")
        assertEquals(2_800L, replay.target(exact, 3_700L, 0L, 1_100L, writtenOffset = -500L))
        replay.clear()
        assertEquals(700L, replay.target(timeline, 3_600L, 400L, 2_000L))
        replay.select(timeline, 4_800L, 3_000L)
        assertEquals(700L, replay.target(timeline, 0L, 400L, 9_000L))
    }

    @Test
    fun replayFollowsTheNextLineEvenInsideThePreviousReplayWindow() {
        val timeline = LyricsPreviewTimeline.parse("[00:10.00]A\n[00:12.00]B\n[00:16.00]C")
        val replay = LyricReplay()
        assertEquals(8_500L, replay.target(timeline, 10_500L, 0L, 0L))
        assertEquals(10_500L, replay.target(timeline, 12_500L, 0L, 4_000L))
        assertEquals(10_500L, replay.target(timeline, 11_000L, 0L, 4_500L))

        replay.select(timeline, 10_000L, 5_000L)
        assertEquals(10_800L, replay.target(timeline, 12_300L, 300L, 7_000L))
    }

    @Test
    fun replayAfterResetDoesNotInferAnOriginalTimeFromAClippedTimestamp() = runBlocking {
        for (tagDelay in listOf(0L, 2_000L, -200L)) {
            val text = "[offset:${-tagDelay}]\n[00:01.00]A\n[00:05.00]B\n[00:09.00]C"
            val original = LyricsPreviewTimeline.parse(text)
            val shifted = requireNotNull(LyricsPreviewSnapshot(text).withOffset(-5_000L)?.timeline)
            val replay = LyricReplay()
            val first = shifted.lines.first().startMs
            assertEquals(tagDelay, first)
            replay.select(shifted, first, 0L, writtenOffset = -5_000L)
            val position = first.coerceAtLeast(0L) + 500L
            assertEquals((tagDelay - 500L).coerceAtLeast(0L), replay.target(original, position, 0L, 500L))
        }
    }

    @Test
    fun replayStaysOnTheLatestGroupWhenTheShorterVoiceEnds() {
        val timeline = LyricsPreviewTimeline.parse("""
            [00:10.00]v1:<00:10.00>A<00:20.00>
            [00:12.00]v2:<00:12.00>B<00:13.00>
            [00:22.00]v1:<00:22.00>C<00:24.00>
        """.trimIndent())
        val replay = LyricReplay()
        assertEquals(1, timeline.lineIndex(14_000L))
        assertEquals(10_500L, replay.target(timeline, 12_999L, 0L, 0L))
        assertEquals(10_500L, replay.target(timeline, 13_000L, 0L, 1L))
        assertEquals(10_500L, replay.target(timeline, 14_000L, 0L, 1_001L))
        assertEquals(10_800L, replay.target(timeline, 21_300L, 300L, 8_001L))
        assertEquals(20_500L, replay.target(timeline, 22_000L, 0L, 9_001L))
        assertEquals(20_500L, replay.target(timeline, 30_000L, 0L, 17_001L))
    }

    @Test
    fun onlyVisibleTimedDetailsCanStartAnOverlappingRowEarlyForReplay() {
        val timeline = LyricsPreviewTimeline.parse("""
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata">
              <body><div>
                <p begin="10s" end="20s" ttm:agent="v1">A</p>
                <p begin="12s" end="13s" ttm:agent="v2">B<span ttm:role="x-roman" begin="11s" end="15s">bi</span></p>
              </div></body>
            </tt>
        """.trimIndent())
        val replay = LyricReplay()
        assertEquals(10_500L, replay.target(timeline, 11_500L, 0L, 0L))
        val hidden = PlaybackLyricsStyle(romanization = false)
        replay.clear()
        assertEquals(8_500L, replay.target(timeline, 11_500L, 0L, 1L, style = hidden))
        assertEquals(10_500L, replay.target(timeline, 14_000L, 0L, 2L, style = hidden))
    }

    @Test
    fun cancelledAdjustmentNeverEditsDraftAndStaleResultsAreRejected() = runBlocking {
        var draft = raw
        val edit = LyricsAudition.Editor(LyricsPreviewSnapshot(raw), true) { expected, result ->
            (draft == expected).also { if (it) draft = result.text }
        }
        edit.manualOffset = 100L
        edit.start()
        assertEquals(100L, edit.adjustment.value)
        edit.adjustment.change(-3_000L)
        val proposal = requireNotNull(edit.lyrics.withOffset(-3_000L))
        assertTrue(proposal.text.contains("[00:00.000]"))
        assertEquals(raw, proposal.withOffset(0L)?.text)
        edit.close()
        assertNull(edit.adjustment.value)
        assertEquals(raw, draft)
        assertEquals(100L, edit.manualOffset)
        draft = "changed"
        assertFalse(edit.confirm(proposal))
        assertEquals("changed", draft)
        assertFalse(edit.applied)
    }

    @Test
    fun closingPreviewDiscardsOnlyTheUnconfirmedAdjustment() = runBlocking {
        val session = LyricsAudition.Candidate(first, raw, listOf(first, second))
        session.start()
        assertTrue(session.confirm(requireNotNull(session.lyrics.withOffset(300L))))
        session.adjustment.change(-100L)
        session.adjustment.exact = session.lyrics.withOffset(-100L)
        session.adjustment.applying = true
        session.close()
        session.start()
        assertEquals(300L, session.lyrics.offsetMs)
        assertNull(session.adjustment.value)
        assertNull(session.adjustment.exact)
        assertFalse(session.adjustment.applying)
    }

    @Test
    fun switchRetainsPerSourceOffsetsAndRejectsFailedOrSupersededRequests() = runBlocking {
        val details = CandidatePreview()
        details.open(first)
        val session = details.prepareAudition(
            first, raw, LyricsRenderConfig(LyricsFormat.PLAIN_LRC, true),
            sources = listOf(SearchSourceUiModel("a", "A", "/a/icon.png"), SearchSourceUiModel("b", "B")),
            choices = listOf(first, second, third),
        )
        assertEquals("/a/icon.png", session.sourceIcons[session.selected.pluginId])
        session.start()
        val shifted = requireNotNull(session.lyrics.withOffset(300L))
        assertTrue(session.confirm(shifted))
        details.clear()
        assertEquals(session, details.session)
        session.select(second)
        session.select(third)
        assertFalse(session.completeCandidateLoad(second, second, shifted))
        assertFalse(session.completeCandidateLoad(third, third, null))
        assertEquals(first, session.selected)
        assertEquals(shifted, session.lyrics)
        session.select(second)
        val next = requireNotNull(LyricsPreviewSnapshot(raw).withOffset(session.offsetFor(second)))
        assertTrue(session.completeCandidateLoad(second, second, next))
        assertNull(session.sourceIcons[session.selected.pluginId])
        assertEquals(0L, session.lyrics.offsetMs)
        assertTrue(session.confirm(requireNotNull(session.lyrics.withOffset(-500L))))
        assertEquals(300L, session.offsetFor(first))
        assertEquals(-500L, session.offsetFor(second))
        session.select(first)
        session.requestApplyLyrics()
        assertFalse(session.applyRequested)
        session.close()
        assertFalse(session.completeCandidateLoad(first, first, shifted))
        assertEquals(second, details.selected)
        details.visible = false
        details.clear()
        assertNull(details.session)
        assertNull(details.selected)
    }

    @Test
    fun combinedSearchRetainsFieldSelectionAndOnlyAppliesRenderedLyrics() = runBlocking {
        val session = LyricsAudition.Candidate(first, raw, null)
        session.start()
        assertTrue(session.confirm(requireNotNull(session.lyrics.withOffset(350L))))
        session.requestApplyLyrics()
        assertFalse(session.applyRequested)
        val preview = LyricsUiState(song = first, content = session.lyrics.text)
        val lyrics = requireNotNull(first.applySelection(setOf(MetadataFieldTarget.LYRICS), preview))
        assertEquals("[offset:+200]\n[00:02.350]Alpha\n[00:05.350]Beta", lyrics.lyrics)
        val title = requireNotNull(first.applySelection(setOf(MetadataFieldTarget.TITLE), preview))
        assertNull(title.lyrics)
    }
}
