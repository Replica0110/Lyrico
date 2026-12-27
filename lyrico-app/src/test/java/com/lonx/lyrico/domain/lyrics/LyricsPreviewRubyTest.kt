package com.lonx.lyrico.domain.lyrics

import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.LyricsRenderConfig
import com.lonx.lyrico.domain.lyrics.document.TtmlWriter
import com.lonx.lyrico.plugin.source.PluginJsonParser
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsPreviewRubyTest {
    @Test
    fun `compound reading keeps its own syllable times and UTF16 base range separate from other tracks`() {
        val raw = ttml("""
            <p begin="1s" end="4s">🎵(<span tts:ruby="container">
              <span tts:ruby="base"> 京都 </span>
              <span tts:ruby="textContainer">
                <span tts:ruby="text" begin="1.1s" end="1.4s">きょ</span>
                <span tts:ruby="text" begin="1.4s" end="1.6s">う</span>
                <span tts:ruby="text" begin="1.7s" end="2.2s">と</span>
              </span>
            </span>)!<span ttm:role="x-roman">Kyoto</span><span ttm:role="x-translation">译文</span></p>
        """)
        val timeline = LyricsPreviewTimeline.parse(raw)
        assertTrue(timeline.hasTiming)
        assertTrue(timeline.hasRuby)
        val line = timeline.lines.single()
        assertEquals("🎵( 京都 )!", line.text)
        val ruby = line.ruby.single()
        assertEquals("京都", line.text.substring(ruby.startOffset, ruby.endOffset))
        assertEquals("きょうと", ruby.text)
        assertEquals(1_100L, ruby.startMs)
        assertEquals(2_200L, ruby.endMs)
        assertEquals(
            listOf(
                LyricsPreviewWord(1_100L, 1_400L, 0, 2),
                LyricsPreviewWord(1_400L, 1_600L, 2, 3),
                LyricsPreviewWord(1_700L, 2_200L, 3, 4),
            ),
            ruby.words,
        )
        assertEquals(listOf("Kyoto", "译文"), line.details.map { it.text })
        assertTrue(line.details.all { it.words.isEmpty() })
        assertEquals("🎵( 京都 )!\nKyoto\n译文", timeline.plainText(showRomanization = true, showTranslation = true))
        assertEquals(line.text, timeline.plainText(showRomanization = false, showTranslation = false))

        val document = requireNotNull(LyricsParser.parseDocumentOrNull(raw))
        val reloaded = LyricsPreviewTimeline.parse(TtmlWriter.write(document)).lines.single()
        assertEquals(ruby, reloaded.ruby.single())
    }

    @Test
    fun `individually timed ideographs use distinct readings even for supplementary characters`() {
        val timeline = LyricsPreviewTimeline.parse(ttml("""
            <p begin="1s" end="3s"><span tts:ruby="container">
              <span tts:ruby="base">𠮷日</span>
              <span tts:ruby="text" begin="1.1s" end="1.3s">吉音</span>
              <span tts:ruby="text" begin="1.6s" end="2.6s">日音</span>
            </span></p>
        """))
        val line = timeline.lines.single()
        assertEquals(listOf("𠮷", "日"), line.ruby.map { line.text.substring(it.startOffset, it.endOffset) })
        assertEquals(listOf("吉音", "日音"), line.ruby.map { it.text })
        assertEquals(
            listOf(LyricsPreviewWord(1_100L, 1_300L, 0, 2), LyricsPreviewWord(1_600L, 2_600L, 2, 3)),
            line.words,
        )
    }

    @Test
    fun `timed parent spans transfer their time without adding annotation text to the lyric`() {
        val timeline = LyricsPreviewTimeline.parse(ttml("""
            <p><span begin="1s" end="2s"><span tts:ruby="container">
              <span tts:ruby="base">銀行</span><span tts:ruby="text">ngan4 hong4</span>
            </span></span></p>
        """))
        val line = timeline.lines.single()
        assertEquals("銀行", line.text)
        assertEquals(1_000L, line.startMs)
        assertEquals(2_000L, line.endMs)
        assertEquals(LyricsPreviewRuby(0, 2, "ngan4 hong4", 1_000L, 2_000L), line.ruby.single())
        assertFalse(timeline.hasRomanization)
        assertFalse(timeline.hasTranslation)
    }

    @Test
    fun `static ruby remains visible without manufacturing a seek target or word timing`() {
        val paragraph = """<p><span tts:ruby="container"><span tts:ruby="base">茶</span><span tts:ruby="text">ちゃ</span></span>。</p>"""
        val timeline = LyricsPreviewTimeline.parse(ttml(paragraph))
        assertTrue(timeline.hasRuby)
        assertFalse(timeline.hasTiming)
        assertEquals(-1, timeline.lineIndex(0L))
        val line = timeline.lines.single()
        assertEquals("茶。", line.text)
        assertEquals("ちゃ", line.ruby.single().text)
        assertNull(line.ruby.single().startMs)
        assertNull(line.ruby.single().endMs)
        val timed = LyricsPreviewTimeline.parse(ttml(paragraph.replace("<p>", """<p begin="1s" end="2s">""")))
        assertTrue(timed.hasTiming)
        assertTrue(timed.lines.single().words.isEmpty())
        assertTrue(timed.hasRuby)
    }

    @Test
    fun `separate reading and translation lines do not create ruby`() {
        val timeline = LyricsPreviewTimeline.parse("[00:01.00]茶\n[00:01.00]cha\n[00:01.00]tea")
        assertTrue(timeline.hasRomanization)
        assertTrue(timeline.hasTranslation)
        assertFalse(timeline.hasRuby)
        assertTrue(timeline.lines.single().ruby.isEmpty())
    }

    @Test
    fun `structured plugin syllables with missing boundaries follow the TTML writer`() {
        val result = requireNotNull(PluginJsonParser(Json).parseLyrics("""
            {"type":"structured","original":[[1000,2100,[[1100,2000,"茶",[[null,1500,"ち"],[null,null,"ゃ"]]]]]]}
        """.trimIndent()))
        val raw = LyricsRenderer.render(result, LyricsRenderConfig(LyricsFormat.TTML, showRomanization = true))
        val line = LyricsPreviewTimeline.parse(raw).lines.single()
        val ruby = line.ruby.single()
        assertEquals("茶", line.text)
        assertEquals("ちゃ", ruby.text)
        assertEquals(
            listOf(LyricsPreviewWord(1_100L, 1_500L, 0, 1), LyricsPreviewWord(1_500L, 2_000L, 1, 2)),
            ruby.words,
        )
    }

    private fun ttml(body: String): String = """
        <tt xmlns="http://www.w3.org/ns/ttml" xmlns:tts="http://www.w3.org/ns/ttml#styling"
            xmlns:ttm="http://www.w3.org/ns/ttml#metadata"><body><div>$body</div></body></tt>
    """.trimIndent()
}
