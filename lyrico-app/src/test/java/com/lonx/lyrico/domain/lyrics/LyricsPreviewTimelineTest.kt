package com.lonx.lyrico.domain.lyrics

import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.LyricsRenderConfig
import com.lonx.lyrico.data.lyrics.document.LyricsTrackType.Romanization
import com.lonx.lyrico.data.lyrics.document.LyricsTrackType.Translation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsPreviewTimelineTest {
    @Test
    fun `untimed text remains readable and empty input has no active row`() {
        val text = "第一行\n\n第二行"
        val timeline = LyricsPreviewTimeline.parse(text)
        assertTrue(timeline.lines.isEmpty())
        assertEquals(-1, timeline.lineIndex(0L))
        assertEquals(text, timeline.plainText(showRomanization = false, showTranslation = false))
        for (raw in listOf(" \n ", "[00:01.00]", "[00:01.00]...", "[999999999999999999999:00.00]bad")) {
            val empty = LyricsPreviewTimeline.parse(raw)
            assertTrue(empty.lines.isEmpty())
            assertEquals("", empty.plainText(showRomanization = true, showTranslation = true))
        }
    }

    @Test
    fun `seek uses time order and copy keeps original document order`() {
        val timeline = LyricsPreviewTimeline.parse("[00:05.00]B\n[00:01.00]A\n[00:09.00]C")
        assertEquals("B\nA\nC", timeline.plainText(showRomanization = true, showTranslation = true))
        assertEquals(listOf("A", "B", "C"), timeline.lines.map { it.text })
        assertEquals(listOf(5_000L, 9_000L, 14_000L), timeline.lines.map { it.endMs })
        assertEquals(2, timeline.lineIndex(9_001L))
        assertEquals(0, timeline.lineIndex(4_999L))
        assertEquals(1, timeline.lineIndex(5_000L))
        assertEquals(-1, timeline.lineIndex(999L))
        assertFalse(timeline.hasTranslation)
        assertFalse(timeline.hasRomanization)
    }

    @Test
    fun `the latest group holds while a previous voice can finish its own words`() {
        val timeline = LyricsPreviewTimeline.parse("""
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata">
              <body><div>
                <p begin="1s" end="5s" ttm:agent="v1"><span begin="1s" end="5s">Long</span></p>
                <p begin="2s" end="3s" ttm:agent="v2">Short</p>
                <p begin="8s" end="9s" ttm:agent="v1">Next</p>
              </div></body>
            </tt>
        """.trimIndent())
        assertEquals(listOf(5_000L, 3_000L, 9_000L), timeline.lines.map { it.endMs })
        assertEquals(5_000L, timeline.lines.first().words.single().endMs)
        assertTrue(timeline.isTrackActive(0, 4_999L))
        assertFalse(timeline.isTrackActive(0, 5_000L))
        assertTrue(timeline.isTrackActive(1, 3_000L))
        assertTrue(timeline.isTrackActive(1, 7_999L))
        assertFalse(timeline.isTrackActive(1, 8_000L))
        assertTrue(timeline.isTrackActive(2, 9_000L))
        assertTrue(timeline.isTrackActive(2, 60_000L))
    }

    @Test
    fun `simultaneous voices switch together and the final group holds through the outro`() {
        val timeline = LyricsPreviewTimeline.parse("""
            [00:01.00]v1:<00:01.00>A<00:02.00>
            [00:01.00]v2:<00:01.00>B<00:03.00>
            [00:05.00]v1:<00:05.00>C<00:06.00>
            [00:05.00]v2:<00:05.00>D<00:07.00>
        """.trimIndent())
        fun active(time: Long) = timeline.lines.indices.filter { timeline.isTrackActive(it, time) }
        assertTrue(active(999L).isEmpty())
        assertEquals(listOf(0, 1), active(1_000L))
        assertEquals(listOf(0, 1), active(2_000L))
        assertEquals(listOf(0, 1), active(4_999L))
        assertEquals(listOf(2, 3), active(5_000L))
        assertEquals(listOf(2, 3), active(60_000L))
        assertEquals(listOf(0, 1), active(3_000L))
    }

    @Test
    fun `details keep their own starts but their ends cannot extend a line into the next group`() {
        val timeline = LyricsPreviewTimeline.parse("""
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata">
              <body><div>
                <p begin="1s" end="3s">甲
                  <span ttm:role="x-roman" begin="1.2s" end="2s">jia</span>
                  <span ttm:role="x-translation" begin="1s" end="5s">A</span>
                </p>
                <p begin="4s" end="6s">乙</p>
              </div></body>
            </tt>
        """.trimIndent())
        val (reading, translation) = timeline.lines.first().details
        assertFalse(timeline.isTrackActive(0, 1_199L, reading))
        assertTrue(timeline.isTrackActive(0, 1_200L, reading))
        assertTrue(timeline.isTrackActive(0, 3_999L, reading))
        assertFalse(timeline.isTrackActive(0, 4_000L, reading))
        assertFalse(timeline.isTrackActive(0, 4_000L))
        assertEquals(5_000L, translation.endMs)
        assertTrue(timeline.isTrackActive(0, 3_999L, translation))
        assertFalse(timeline.isTrackActive(0, 4_000L, translation))
        assertFalse(timeline.isRowActive(0, 4_000L, showRomanization = true, showTranslation = true))
        assertFalse(timeline.isRowActive(0, 4_000L, showRomanization = true, showTranslation = false))
    }

    @Test
    fun `empty timestamps end repeated lines without stealing same time translations`() {
        val raw = """
            [offset:250]
            [00:01.00][00:09.00]A
            [00:04.00]
            [00:06.00]
            [00:06.00]B
            [00:06.00]乙
        """.trimIndent()
        val timeline = LyricsPreviewTimeline.parse(raw.replace("[00:06.00]\n", "[00:06.00]  \n"))
        assertEquals(listOf("A", "B", "A"), timeline.lines.map { it.text })
        assertEquals(listOf(750L, 5_750L, 8_750L), timeline.lines.map { it.startMs })
        assertEquals(3_750L, timeline.lines.first().endMs)
        assertTrue(timeline.isTrackActive(0, 5_749L))
        assertFalse(timeline.isTrackActive(0, 5_750L))
        assertEquals(0, timeline.lineIndex(4_000L))
        assertEquals(LyricsPreviewDetail(Translation, "乙", emptyList()), timeline.lines[1].details.single())
        assertTrue(timeline.lines.all { it.words.isEmpty() })
        assertEquals(1_500L, requireNotNull(LyricsParser.parseOrNull(raw)).original.first().end)
    }

    @Test
    fun `positive offset retains word progress that predates the start of playback`() {
        val timeline = LyricsPreviewTimeline.parse("[offset:1500]\n[00:00.00]A[00:01.00]B[00:02.00]")
        val line = timeline.lines.single()
        assertEquals(0, timeline.lineIndex(0L))
        assertEquals(-1_500L, line.startMs)
        assertEquals(500L, line.endMs)
        assertEquals(
            listOf(LyricsPreviewWord(-1_500L, -500L, 0, 1), LyricsPreviewWord(-500L, 500L, 1, 2)),
            line.words,
        )
    }

    @Test
    fun `enhanced LRC keeps word gaps and copy matches all original track switches`() {
        val raw = """
            [offset:-200]
            [00:01.00]<00:01.10>甲<00:01.40><00:01.60>乙<00:02.00>
            [00:01.00]<00:01.10>jia<00:01.60>yi<00:02.00>
            [00:01.00]AB
            [00:06.00]下一行
        """.trimIndent()
        val timeline = LyricsPreviewTimeline.parse(raw)
        assertTrue(timeline.hasRomanization)
        assertTrue(timeline.hasTranslation)
        val line = timeline.lines.first()
        assertEquals("甲乙", line.text)
        assertEquals(
            listOf(
                LyricsPreviewDetail(Romanization, "jia yi", listOf(
                    LyricsPreviewWord(1_300L, 1_800L, 0, 4), LyricsPreviewWord(1_800L, 2_200L, 4, 6),
                )),
                LyricsPreviewDetail(Translation, "AB", emptyList()),
            ),
            line.details,
        )
        assertEquals(1_200L, line.startMs)
        assertEquals(2_200L, line.endMs)
        assertEquals(
            listOf(LyricsPreviewWord(1_300L, 1_600L, 0, 1), LyricsPreviewWord(1_800L, 2_200L, 1, 2)),
            line.words,
        )
        val parsed = requireNotNull(LyricsParser.parseOrNull(raw))
        for (romanization in listOf(true, false)) {
            for (translation in listOf(true, false)) {
                val config = LyricsRenderConfig(
                    format = LyricsFormat.PLAIN_LRC,
                    showRomanization = romanization,
                    showTranslation = translation,
                    onlyTranslationIfAvailable = false,
                    removeEmptyLines = true,
                )
                assertEquals(LyricsRenderer.renderPlainText(parsed, config), timeline.plainText(romanization, translation))
            }
        }
    }

    @Test
    fun `unclosed verbatim LRC words inherit next line while explicit short words end on time`() {
        val raw = "[00:01.00]A[00:01.75]B\n[00:04.00]C[00:04.50]\n[00:08.00]D"
        val timeline = LyricsPreviewTimeline.parse(raw)
        assertEquals(4_000L, timeline.lines.first().words.last().endMs)
        assertEquals(4_500L, timeline.lines[1].words.single().endMs)
        assertEquals(4_500L, timeline.lines[1].endMs)
    }

    @Test
    fun `TTML retains timed spans with untimed punctuation and UTF16 offsets`() {
        val raw = """
            <tt xmlns="http://www.w3.org/ns/ttml"><body><div>
              <p begin="1s" end="4s">(<span begin="1s" end="2s">🎵</span> <span begin="2.5s" end="3s">乙</span>)</p>
            </div></body></tt>
        """.trimIndent()
        val line = LyricsPreviewTimeline.parse(raw).lines.single()
        assertEquals("(🎵 乙)", line.text)
        assertEquals(4_000L, line.endMs)
        assertEquals(
            listOf(LyricsPreviewWord(1_000L, 2_000L, 0, 4), LyricsPreviewWord(2_500L, 3_000L, 4, 6)),
            line.words,
        )
    }

    @Test
    fun `TTML links simultaneous voices by key and retains translated empty anchors`() {
        val raw = """
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:itunes="http://music.apple.com/lyric-ttml-internal">
              <head><metadata><iTunesMetadata xmlns="http://music.apple.com/lyric-ttml-internal">
                <translations><translation><text for="b">乙</text><text for="a">甲</text></translation></translations>
                <transliterations><transliteration><text for="a">jia</text></transliteration></transliterations>
              </iTunesMetadata></metadata></head>
              <body><div>
                <p begin="1s" end="3s" itunes:key="a">A</p>
                <p begin="1s" end="2s" itunes:key="b"></p>
              </div></body>
            </tt>
        """.trimIndent()
        val timeline = LyricsPreviewTimeline.parse(raw)
        assertEquals(listOf("甲", "乙"), timeline.lines.map { it.details.single { d -> d.type == Translation }.text })
        assertEquals(listOf(3_000L, 2_000L), timeline.lines.map { it.endMs })
        assertEquals("A\njia\n甲\n乙", timeline.plainText(showRomanization = true, showTranslation = true))
        assertEquals("A", timeline.plainText(showRomanization = false, showTranslation = false))
    }

    @Test
    fun `TTML infers paragraph time from words and keeps concurrent inline translations separate`() {
        val raw = """
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata">
              <body><div>
                <p ttm:agent="v1"><span begin="1s" end="3s">A</span><span ttm:role="x-translation">甲</span></p>
                <p ttm:agent="v2"><span begin="1s" end="2s">B</span><span ttm:role="x-translation">乙</span></p>
              </div></body>
            </tt>
        """.trimIndent()
        val timeline = LyricsPreviewTimeline.parse(raw)
        assertEquals(0, timeline.lineIndex(1_000L))
        assertEquals(listOf("甲", "乙"), timeline.lines.map { it.details.single().text })
        assertEquals(listOf(1_000L, 1_000L), timeline.lines.map { it.startMs })
        assertEquals(listOf(3_000L, 2_000L), timeline.lines.map { it.endMs })
        assertTrue(requireNotNull(LyricsParser.parseOrNull(raw)).original.isEmpty())
    }

    @Test
    fun `untimed TTML provides static text and track switches without artificial playback cues`() {
        val raw = """
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata">
              <body><div>
                <p>A<span ttm:role="x-roman">jia</span><span ttm:role="x-translation">甲</span></p>
                <p>B<span ttm:role="x-translation">乙</span></p>
              </div></body>
            </tt>
        """.trimIndent()
        val timeline = LyricsPreviewTimeline.parse(raw)
        assertEquals(listOf("A", "B"), timeline.lines.map { it.text })
        assertFalse(timeline.hasTiming)
        assertFalse(timeline.isTrackActive(0, 0L))
        assertFalse(timeline.isRowActive(1, 5_000L, showRomanization = true, showTranslation = true))
        assertEquals(-1, timeline.lineIndex(0L))
        assertTrue(timeline.hasRomanization)
        assertTrue(timeline.hasTranslation)
        assertEquals("A\njia\n甲\nB\n乙", timeline.plainText(showRomanization = true, showTranslation = true))
        assertEquals("A\nB", timeline.plainText(showRomanization = false, showTranslation = false))
    }
}
