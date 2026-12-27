package com.lonx.lyrico.domain.lyrics

import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.domain.lyrics.LyricsPreviewVoice.Group
import com.lonx.lyrico.domain.lyrics.LyricsPreviewVoice.Lead
import com.lonx.lyrico.domain.lyrics.LyricsPreviewVoice.Second
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsPreviewVoiceTest {
    @Test
    fun simultaneousVoicesKeepTheirOwnWordsAndAuxiliaryTracksEvenWhenSecondSingsFirst() {
        val raw = """
            [00:01.00]v2:<00:01.10>🎵<00:01.40>乙<00:03.50>
            [00:01.00]v1:<00:01.00>甲<00:02.00>
            [00:01.00]v1:jia
            [00:01.00]v2:yi
            [00:01.00]v1:A
            [00:01.00]v2:B
            [00:03.00]v1:末
        """.trimIndent()
        val timeline = LyricsPreviewTimeline.parse(raw)
        assertTrue(timeline.isDuet)
        assertEquals(listOf(Second, Lead, Lead), timeline.lines.map { it.voice })
        assertEquals(listOf("v2", "v1", "v1"), timeline.lines.map { it.agentId })
        assertEquals("🎵乙\nyi\nB\n甲\njia\nA\n末", timeline.plainText(true, true))
        assertEquals(0, timeline.lineIndex(1_000L))
        assertEquals(2, timeline.lineIndex(3_000L))
        assertEquals(
            listOf(LyricsPreviewWord(1_100, 1_400, 0, 2), LyricsPreviewWord(1_400, 3_500, 2, 3)),
            timeline.lines.first().words,
        )
    }

    @Test
    fun onlyMarkersBeforeTheFirstLyricAreConsumedAndAnOverlapCannotTruncateLaterWords() {
        val raw = """
            v1:[00:01.00]<00:01.00>A<00:02.50>B
            [00:01.50]<00:01.50>v2： 乙<00:02.00>
            [00:04.00][00:08.00]v1: 复
            [00:05.00]literal v1: text
            [00:06.00]<00:06.00>X<00:06.50>v2:Y<00:07.00>
        """.trimIndent()
        val lines = LyricsPreviewTimeline.parse(raw).lines
        assertEquals(listOf("AB", "乙", "复", "literal v1: text", "Xv2:Y", "复"), lines.map { it.text })
        assertEquals(listOf("v1", "v2", "v1", null, null, "v1"), lines.map { it.agentId })
        assertEquals(LyricsPreviewWord(2_500L, 4_000L, 1, 2), lines.first().words.last())
        assertEquals(LyricsPreviewWord(1_500L, 2_000L, 0, 1), lines[1].words.single())
        assertEquals("v1: plain text", LyricsPreviewTimeline.parse("v1: plain text").plainText(true, true))
    }

    @Test
    fun customAgentsUseDeclaredOrderAndKeyedMetadataOnlyOverridesItsOwnParagraph() {
        val timeline = LyricsPreviewTimeline.parse("""
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata"
                xmlns:tts="http://www.w3.org/ns/ttml#styling" xmlns:itunes="http://music.apple.com/lyric-ttml-internal">
              <head><metadata>
                <ttm:agent xml:id="choir" type="group"/><ttm:agent xml:id="unused" type="person"/>
                <ttm:agent xml:id="alto" type="person"/><ttm:agent xml:id="tenor" type="person"/>
                <iTunesMetadata xmlns="http://music.apple.com/lyric-ttml-internal">
                  <translations><translation><text for="b">B</text></translation></translations>
                  <transliterations><transliteration><text for="b">yi</text></transliteration></transliterations>
                </iTunesMetadata>
              </metadata></head>
              <body><div ttm:agent="alto">
                <p begin="1s" end="4s" ttm:agent="tenor" itunes:key="b">乙<span ttm:role="x-translation">old</span></p>
                <p begin="1s" end="3s" itunes:key="a"><span tts:ruby="container"><span tts:ruby="base">甲</span><span tts:ruby="text" begin="1.1s" end="2.7s">こう</span></span><span ttm:role="x-roman">jia</span><span ttm:role="x-translation">A</span></p>
                <p begin="3.5s" end="5s" ttm:agent="choir">合</p>
                <p begin="5s" end="6s" ttm:agent="alto tenor">同</p>
              </div></body>
            </tt>
        """.trimIndent())
        assertTrue(timeline.isDuet)
        assertEquals(listOf(Second, Lead, Group, Group), timeline.lines.map { it.voice })
        assertEquals(listOf("tenor", "alto", "choir", "alto tenor"), timeline.lines.map { it.agentId })
        assertEquals("乙\nyi\nB\n甲\njia\nA\n合\n同", timeline.plainText(true, true))
        assertEquals("こう", timeline.lines[1].ruby.single().text)
        assertEquals(LyricsPreviewWord(1_100L, 2_700L, 0, 1), timeline.lines[1].words.single())
    }

    @Test
    fun backgroundTimingAndSingerAreIndependentAndDoNotCreateAnotherSoloist() {
        val timeline = LyricsPreviewTimeline.parse("""
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata">
              <body><div>
                <p begin="1s" end="5s" ttm:agent="solo">主<span ttm:role="x-bg" ttm:agent="v2"><span begin="2s" end="2.8s">和</span></span><span ttm:role="x-bg" begin="3s" end="4s">声</span></p>
                <p begin="5s" end="6s" ttm:agent="v1000">合</p>
              </div></body>
            </tt>
        """.trimIndent())
        assertFalse(timeline.isDuet)
        assertEquals(listOf(Lead, Second, Lead, Group), timeline.lines.map { it.voice })
        assertEquals(listOf(false, true, true, false), timeline.lines.map { it.isBackground })
        assertEquals(listOf("solo", "v2", "solo", "v1000"), timeline.lines.map { it.agentId })
        assertEquals(listOf(1_000L, 2_000L, 3_000L, 5_000L), timeline.lines.map { it.startMs })
        assertEquals(listOf(5_000L, 2_800L, 4_000L, 6_000L), timeline.lines.map { it.endMs })
        assertEquals("主\n合", timeline.plainText(true, true))
    }

    @Test
    fun untimedSingersRemainStructuredAndBackgroundAloneRemainsReadable() {
        fun preview(content: String) = LyricsPreviewTimeline.parse(
            """<tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata"><body><div>$content</div></body></tt>"""
        )
        val duet = preview("""<p ttm:agent="v2">乙</p><p ttm:agent="v1">甲</p>""")
        assertTrue(duet.isDuet)
        assertFalse(duet.hasTiming)
        assertEquals(listOf(Second, Lead), duet.lines.map { it.voice })
        assertEquals(-1, duet.lineIndex(1_000L))
        val timed = preview("""<p><span ttm:role="x-bg" begin="1s" end="2s">和声</span></p>""")
        assertTrue(timed.lines.single().isBackground)
        assertEquals(0, timed.lineIndex(1_000L))
        assertEquals("和声", timed.plainText(true, true))
        val untimed = preview("""<p ttm:role="x-bg">和声</p>""")
        assertFalse(untimed.hasTiming)
        assertTrue(untimed.lines.single().isBackground)
        assertEquals("和声", untimed.plainText(true, true))
    }

    @Test
    fun convertingUnkeyedDuetPreservesInlineTranslationAndLiteralText() {
        val raw = """
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata">
              <body><div>
                <p begin="1s" end="2s" ttm:agent="v1">甲<span ttm:role="x-translation">A</span></p>
                <p begin="1s" end="2s" ttm:agent="v2">乙<span ttm:role="x-translation">B</span></p>
                <p begin="2s" end="3s">literal v2: text</p>
              </div></body>
            </tt>
        """.trimIndent()
        val converted = LyricsFormatConverter.convert(raw, LyricsFormat.ENHANCED_LRC) as LyricsProcessingResult.Changed
        val lines = LyricsPreviewTimeline.parse(converted.text).lines
        assertEquals(listOf("甲", "乙", "literal v2: text"), lines.map { it.text })
        assertEquals(listOf("A", "B", null), lines.map { it.details.singleOrNull()?.text })
        assertNull(lines.last().agentId)
    }
}
