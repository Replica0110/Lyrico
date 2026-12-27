package com.lonx.lyrico.domain.lyrics

import com.lonx.lyrico.data.lyrics.document.LyricsTrackType.Romanization
import com.lonx.lyrico.data.lyrics.document.LyricsTrackType.Translation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsPreviewDetailTest {
    @Test
    fun onlyVisibleTracksOfferSwitchesButPlainTextStillIncludesUntimedParagraphs() {
        val timeline = LyricsPreviewTimeline.parse("""
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata">
              <body><div><p begin="1s" end="2s">A</p>
                <p>B<span ttm:role="x-roman">bi</span><span ttm:role="x-translation">乙</span></p>
              </div></body>
            </tt>
        """.trimIndent())
        assertEquals("A", timeline.lines.single().text)
        assertFalse(timeline.hasRomanization)
        assertFalse(timeline.hasTranslation)
        assertEquals("A\nB\nbi\n乙", timeline.plainText(true, true))
    }

    @Test
    fun verbatimLrcRetainsAllRowsAndTheirIndependentWordRanges() {
        val timeline = LyricsPreviewTimeline.parse("""
            [offset:250]
            [00:01.00]甲[00:01.40]乙[00:02.00]
            [00:01.00]jia[00:01.30]  [00:01.60]yi[00:02.30]
            [00:01.00]整行
            [00:01.00]🎵  [00:01.20][00:01.70]AB[00:02.10]
            [00:01.00]C[00:02.20]D
            [00:04.00]下
        """.trimIndent())
        val line = timeline.lines.first()
        assertEquals(1_750L, line.endMs)
        assertEquals(listOf(Romanization, Translation, Translation, Translation), line.details.map { it.type })
        assertEquals(listOf("jia  yi", "整行", "🎵  AB", "CD"), line.details.map { it.text })
        assertEquals(
            listOf(
                LyricsPreviewWord(750, 1_050, 0, 3),
                LyricsPreviewWord(1_050, 1_350, 3, 5),
                LyricsPreviewWord(1_350, 2_050, 5, 7),
            ),
            line.details[0].words,
        )
        assertTrue(line.details[1].words.isEmpty())
        assertEquals(
            listOf(LyricsPreviewWord(750, 950, 0, 4), LyricsPreviewWord(1_450, 1_850, 4, 6)),
            line.details[2].words,
        )
        assertEquals(
            listOf(LyricsPreviewWord(750, 1_950, 0, 1), LyricsPreviewWord(1_950, 3_750, 1, 2)),
            line.details[3].words,
        )
        assertEquals("甲乙\njia  yi\n整行\n🎵  AB\nCD\n下", timeline.plainText(true, true))
        assertEquals("甲乙\njia  yi\n下", timeline.plainText(true, false))
        assertEquals("甲乙\n整行\n🎵  AB\nCD\n下", timeline.plainText(false, true))
    }

    @Test
    fun twoRowsDoNotNeedARoleGuessForTheSecondRowToHaveWordTiming() {
        val timeline = LyricsPreviewTimeline.parse("""
            [00:01.00]甲乙
            [00:01.00]<00:01.15>jia  <00:01.75>yi
            [00:03.00]下
        """.trimIndent())
        val line = timeline.lines.first()
        assertTrue(line.words.isEmpty())
        assertFalse(timeline.hasRomanization)
        assertTrue(timeline.hasTranslation)
        assertEquals(
            LyricsPreviewDetail(Translation, "jia  yi", listOf(
                LyricsPreviewWord(1_150, 1_750, 0, 5), LyricsPreviewWord(1_750, 3_000, 5, 7),
            )),
            line.details.single(),
        )
    }

    @Test
    fun concurrentEnhancedLrcSingersAndUntaggedLyricsKeepTheirOwnDetails() {
        val lines = LyricsPreviewTimeline.parse("""
            [00:01.00]v2:<00:01.10>乙<00:01.50>
            [00:01.00]v1:甲
            [00:01.00]丙
            [00:01.00]v1:<00:01.10>jia<00:01.40>
            [00:01.00]<00:01.30>bing<00:02.20>
            [00:01.00]v2:<00:01.20>yi<00:02.00>
            [00:01.00]v1:A
            [00:01.00]v2:<00:01.25>B<00:01.55>
            [00:01.00]C
        """.trimIndent()).lines
        assertEquals(listOf("v2", "v1", null), lines.map { it.agentId })
        assertEquals(listOf("yi", "B", "jia", "A", "bing", "C"), lines.flatMap { it.details }.map { it.text })
        assertEquals(
            listOf(
                LyricsPreviewWord(1_200, 2_000, 0, 2), LyricsPreviewWord(1_250, 1_550, 0, 1),
                LyricsPreviewWord(1_100, 1_400, 0, 3), LyricsPreviewWord(1_300, 2_200, 0, 4),
            ),
            lines.flatMap { line -> line.details.flatMap { it.words } },
        )
    }

    @Test
    fun ttmlSiblingRolesTimeWordsButASingleRoleStillTimesTheWholePhrase() {
        val raw = """
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata">
              <body><div>
                <p>甲乙
                  <span ttm:role="x-roman" begin="1s" end="1.4s">jia</span>
                  <span ttm:role="x-translation" begin="0.9s" end="1.3s">A</span>
                  <span ttm:role="x-roman" begin="1.6s" end="2.1s">yi</span>
                  <span ttm:role="x-translation" begin="1.4s" end="2s">B</span>
                </p>
                <p begin="3s" end="5s">丙
                  <span ttm:role="x-roman" begin="3s" end="5s">bing</span>
                  <span ttm:role="x-translation" begin="3s" end="5s"><span begin="3.2s" end="4.8s">C</span></span>
                </p>
              </div></body>
            </tt>
        """.trimIndent()
        val timeline = LyricsPreviewTimeline.parse(raw)
        assertEquals(0, timeline.lineIndex(900L))
        val (first, second) = timeline.lines
        assertTrue(first.words.isEmpty())
        assertEquals(900L, first.startMs)
        assertEquals(2_100L, first.endMs)
        assertEquals(listOf("jia yi", "AB"), first.details.map { it.text })
        assertEquals(
            listOf(LyricsPreviewWord(1_000, 1_400, 0, 4), LyricsPreviewWord(1_600, 2_100, 4, 6)),
            first.details.first().words,
        )
        assertEquals(
            listOf(LyricsPreviewWord(900, 1_300, 0, 1), LyricsPreviewWord(1_400, 2_000, 1, 2)),
            first.details.last().words,
        )
        assertTrue(second.details.first().words.isEmpty())
        assertEquals(LyricsPreviewWord(3_200, 4_800, 0, 1), second.details.last().words.single())

        val regular = requireNotNull(LyricsParser.parseDocumentOrNull(raw.replace("<p>", """<p begin="1s">""")))
        assertTrue(regular.tracks.single { it.type == Romanization }.lines.first().words.isEmpty())
    }

    @Test
    fun keyedTtmlLanguagesKeepOwnTimingAndKanaSpacingWithoutDuplicatingInlineFallback() {
        val line = LyricsPreviewTimeline.parse("""
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata"
                xmlns:itunes="http://music.apple.com/lyric-ttml-internal">
              <head><metadata><iTunesMetadata xmlns="http://music.apple.com/lyric-ttml-internal">
                <transliterations><transliteration xml:lang="ja-Hira">
                  <text for="a"><span begin="0.8s" end="1.2s">か</span><span begin="1.5s" end="2.4s">な</span></text>
                </transliteration></transliterations>
                <translations>
                  <translation xml:lang="zh"><text for="a">假名</text></translation>
                  <translation xml:lang="en"><text for="a"><span begin="1.2s" end="2.1s">kana</span></text></translation>
                </translations>
              </iTunesMetadata></metadata></head>
              <body><div><p begin="1s" end="2s" itunes:key="a">仮名<span ttm:role="x-translation">假名</span></p></div></body>
            </tt>
        """.trimIndent()).lines.single()
        assertEquals(listOf("かな", "假名", "kana"), line.details.map { it.text })
        assertEquals(
            listOf(LyricsPreviewWord(800, 1_200, 0, 1), LyricsPreviewWord(1_500, 2_400, 1, 2)),
            line.details.first().words,
        )
        assertEquals(LyricsPreviewWord(1_200, 2_100, 0, 4), line.details.last().words.single())
    }
}
