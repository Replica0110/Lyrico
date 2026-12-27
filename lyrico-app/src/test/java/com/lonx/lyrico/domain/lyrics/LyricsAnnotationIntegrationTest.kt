package com.lonx.lyrico.domain.lyrics

import com.lonx.lyrico.data.lyrics.AnnotationLanguage
import com.lonx.lyrico.data.lyrics.AnnotationOptions
import com.lonx.lyrico.data.lyrics.AnnotationOutput
import com.lonx.lyrico.data.lyrics.AnnotationPolicy
import com.lonx.lyrico.data.lyrics.BuiltInReadings
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.LyricsLine
import com.lonx.lyrico.data.lyrics.LyricsProcessingOptions
import com.lonx.lyrico.data.lyrics.LyricsReadingProvider
import com.lonx.lyrico.data.lyrics.LyricsRenderConfig
import com.lonx.lyrico.data.lyrics.LyricsResult
import com.lonx.lyrico.data.lyrics.LyricsWord
import com.lonx.lyrico.data.lyrics.document.LyricsTrackType
import com.lonx.lyrico.domain.lyrics.document.TtmlParser
import com.lonx.lyrico.domain.lyrics.document.visibleText
import com.lonx.lyrico.phonetics.PhoneticLanguage
import com.lonx.lyrico.phonetics.ReadingToken
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsAnnotationIntegrationTest {
    private val options = AnnotationOptions(enabled = true)
    private val config = LyricsRenderConfig(
        format = LyricsFormat.PLAIN_LRC, showRomanization = true, removeEmptyLines = false, annotation = options
    )
    private val provider = LyricsReadingProvider { language, text, _ ->
        assertEquals(PhoneticLanguage.JAPANESE, language)
        assertEquals("今日は", text)
        listOf(ReadingToken(0, 2, "今日", "キョウ"), ReadingToken(2, 3, "は", "ハ", "ワ"))
    }
    private val raw = "[offset:80]\r\n[00:01.00]今日は\r\n[00:01.00]今天\r\n"

    @Test
    fun bundledReadingsWorkInSearchAndManualProcessingWithoutSetup() {
        for ((language, text, expected) in listOf(
            Triple(AnnotationLanguage.JAPANESE, "今日", "kyō"),
            Triple(AnnotationLanguage.CANTONESE, "銀行", "ngan4 hong4"),
        )) {
            val source = "[00:01.00]$text"
            val generated = "$source\n[00:01.000]$expected"
            val annotation = options.copy(language = language)
            val manual = LyricsProcessingOptions(annotation = annotation)
            assertEquals(generated, LyricsRenderer.renderText(
                source, config.copy(annotation = annotation), readings = BuiltInReadings
            ))
            assertEquals(
                LyricsProcessingResult.Changed(generated),
                LyricsProcessor.process(source, manual, readings = BuiltInReadings)
            )
        }
    }

    @Test
    fun rawSearchAndLocalEditShareTheSameLosslessOutput() {
        val expected = raw.replace("今日は\r\n", "今日は\r\n[00:01.000]kyō wa\r\n")
        val output = LyricsRenderer.renderText(raw, config, readings = provider)
        assertEquals(expected, output)
        val action = LyricsProcessingOptions(annotation = options)
        assertEquals(LyricsProcessingResult.Changed(expected), LyricsProcessor.process(raw, action, readings = provider))
        assertEquals(LyricsProcessingResult.Unchanged, LyricsProcessor.process(output, action, readings = provider))
    }

    @Test
    fun localAnnotationKeepsMixedTtmlTranslationsAndParagraphsTimedOnlyByWords() {
        val source = """
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata" xml:lang="ja">
              <head><metadata><iTunesMetadata xmlns="http://music.apple.com/lyric-ttml-internal">
                <translations><translation><text for="a">First</text></translation></translations>
              </iTunesMetadata></metadata></head>
              <body><div>
                <p key="a" begin="1s" end="2s">今日は</p>
                <p key="b" begin="3s" end="4s">今日は<span ttm:role="x-translation">Second</span></p>
                <p key="c"><span begin="5s" end="6s">今日は</span></p>
              </div></body>
            </tt>
        """.trimIndent()
        val action = LyricsProcessingOptions(annotation = options)
        val result = LyricsProcessor.process(source, action, readings = provider) as LyricsProcessingResult.Changed
        val rendered = LyricsRenderer.renderText(source, config.copy(format = LyricsFormat.TTML), readings = provider)
        assertEquals(result.text, rendered)
        val reread = TtmlParser.parse(result.text)
        val originals = reread.tracks.single { it.type == LyricsTrackType.Original }.lines
        assertEquals(listOf(1_000L, 3_000L, 5_000L), originals.map { it.startMs })
        assertEquals(List(3) { "今日は" }, originals.map { it.visibleText() })
        val translations = reread.tracks.filter { it.type == LyricsTrackType.Translation }.flatMap { it.lines }
        assertEquals(mapOf("L1" to "First", "L2" to "Second"), translations.associate { it.linkKey to it.visibleText() })
        assertEquals(3, reread.tracks.single { it.type == LyricsTrackType.Romanization }.lines.size)
        assertEquals(LyricsProcessingResult.Unchanged, LyricsProcessor.process(result.text, action, readings = provider))
    }

    @Test
    fun localAnnotationKeepsIndependentBackgroundsAndDoesNotInventZeroWordTimes() {
        val source = """
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata"
                xmlns:tts="http://www.w3.org/ns/ttml#styling" xml:lang="ja">
              <body><div>
                <p begin="1s" end="4s">今日は<span ttm:role="x-bg" begin="2s" end="3s" ttm:agent="v2">B</span></p>
                <p begin="2s" end="3s">今日は</p>
                <p><span begin="5s">今日は</span></p>
                <p begin="8s" end="9s"><span tts:ruby="container"><span tts:ruby="base">今日</span><span tts:ruby="text">きょう</span></span>は</p>
              </div></body>
            </tt>
        """.trimIndent()
        val action = LyricsProcessingOptions(annotation = options)
        val result = LyricsProcessor.process(source, action, readings = provider) as LyricsProcessingResult.Changed
        val reread = TtmlParser.parse(result.text, preserveTiming = true)
        val background = reread.tracks.single { it.type == LyricsTrackType.Background }.lines.single()
        assertEquals("L1", background.linkKey)
        assertEquals("v2", background.agentId)
        assertEquals("B", background.visibleText())
        assertEquals(2_000L to 3_000L, background.startMs to background.endMs)
        val originals = reread.tracks.single { it.type == LyricsTrackType.Original }.lines
        assertEquals(5_000L, originals[2].words.single().startMs)
        assertTrue(requireNotNull(originals[2].endMs) > 5_000L)
        val ruby = originals.last().words.first().ruby.single()
        assertEquals(8_000L to 9_000L, ruby.startMs to ruby.endMs)
    }

    @Test
    fun rubyUsesTheNextStartAndThenTheLastTimedWordForMissingEnds() {
        val source = """
            <tt xmlns="http://www.w3.org/ns/ttml" xml:lang="ja">
              <body><div><p><span begin="1s">今日</span><span begin="5s">は</span></p></div></body>
            </tt>
        """.trimIndent()
        val action = LyricsProcessingOptions(annotation = options.copy(output = AnnotationOutput.RUBY))
        val result = LyricsProcessor.process(source, action, readings = provider) as LyricsProcessingResult.Changed
        val line = TtmlParser.parse(result.text).tracks.first().lines.single()
        assertEquals(7_000L, line.endMs)
        assertEquals(listOf(1_000L to 5_000L, 5_000L to 7_000L), line.words.map { it.startMs to it.endMs })
    }

    @Test
    fun localAnnotationSkipsTtmlWithUnwritableUntimedText() {
        val source = """
            <tt xmlns="http://www.w3.org/ns/ttml" xml:lang="ja">
              <body><div><p begin="1s" end="2s">今日は</p><p>Untimed line</p></div></body>
            </tt>
        """.trimIndent()
        val action = LyricsProcessingOptions(annotation = options)
        assertEquals(LyricsProcessingResult.Unchanged, LyricsProcessor.process(source, action, readings = provider))
        val withEmpty = source.replace("</div>", """<p begin="3s" end="4s"/></div>""")
        val target = config.copy(format = LyricsFormat.TTML, removeEmptyLines = true)
        assertEquals(withEmpty, LyricsRenderer.renderText(withEmpty, target, readings = provider))
    }

    @Test
    fun lastWordInheritsParagraphEndWhenConvertingAnnotatedTtmlToTimedLrc() {
        val source = """
            <tt xmlns="http://www.w3.org/ns/ttml" xml:lang="ja">
              <body><div><p begin="1s" end="4s"><span begin="1s" end="2s">今日</span><span begin="2s">は</span></p></div></body>
            </tt>
        """.trimIndent()
        for (format in listOf(LyricsFormat.VERBATIM_LRC, LyricsFormat.ENHANCED_LRC)) {
            val rendered = LyricsRenderer.renderText(source, config.copy(format = format), readings = provider)
            val line = LyricsPreviewTimeline.parse(rendered).lines.single()
            assertEquals(rendered, "今日は", line.text)
            assertEquals(rendered, "kyō wa", line.details.single().text)
            assertEquals(rendered, 4_000L, line.words.last().endMs)
            assertEquals(rendered, 4_000L, line.details.single().words.last().endMs)
        }
    }

    @Test
    fun structuredSearchAnnotatesBeforeTheWriter() {
        val words = listOf(LyricsWord(1000, 1200, "今"), LyricsWord(1200, 1400, "日"), LyricsWord(1400, 1800, "は"))
        val result = LyricsResult(emptyMap(), listOf(LyricsLine(1000, 1800, words)), null, null)
        val rendered = LyricsRenderer.render(result, config.copy(format = LyricsFormat.ENHANCED_LRC), readings = provider)
        assertTrue(rendered, rendered.contains("<00:01.000>kyō <00:01.400>wa<00:01.800>"))
    }

    @Test
    fun oldSnapshotsKeepAutomaticReadingsDisabled() {
        val old = Json.decodeFromString<LyricsRenderConfig>("""{"format":"PLAIN_LRC","showRomanization":true}""")
        val never = LyricsReadingProvider { _, _, _ -> throw AssertionError("Unexpected dictionary access") }
        assertEquals(AnnotationOptions(), old.annotation)
        assertEquals(raw, LyricsRenderer.renderText(raw, old.copy(removeEmptyLines = false), readings = never))
    }

    @Test
    fun hiddenSourceReadingsDoNotSuppressLocalGeneration() {
        val source = raw.replace("今天", "original reading\r\n[00:01.00]今天")
        val hidden = LyricsRenderer.renderText(source, config.copy(showRomanization = false), readings = provider)
        assertEquals("[00:00.920]今日は\n[00:00.920]kyō wa\n[00:00.920]今天", hidden)
    }

    @Test
    fun hidingSourceReadingsKeepsReversedTranslationsAcrossSpellingsAndPolicies() {
        val source = """
            [00:01.00]今日は
            [00:01.00]今天
            [00:01.00]kyō wa
            [00:02.00]今日は
            [00:02.00]今日译文
            [00:02.00]kyou wa
            [00:03.00]今日は
            [00:03.00]kyou wa
            [00:03.00]正常顺序
        """.trimIndent()
        val expected = """
            [00:01.000]今日は
            [00:01.000]kyō wa
            [00:01.000]今天
            [00:02.000]今日は
            [00:02.000]kyō wa
            [00:02.000]今日译文
            [00:03.000]今日は
            [00:03.000]kyō wa
            [00:03.000]正常顺序
        """.trimIndent()
        for (policy in AnnotationPolicy.entries) {
            val hidden = config.copy(showRomanization = false, annotation = options.copy(policy = policy))
            assertEquals(expected, LyricsRenderer.renderText(source, hidden, readings = provider))
            assertEquals(expected, LyricsRenderer.renderText(expected, hidden, readings = provider))
        }
    }

    @Test
    fun unrecognizedCharactersInAReadingDoNotDisplaceTheTranslation() {
        val source = "[00:01.00]今日は𠮷\n[00:01.00]kyō wa𠮷\n[00:01.00]Today, Yoshi"
        val hidden = config.copy(showRomanization = false, annotation = AnnotationOptions())
        assertEquals("[00:01.000]今日は𠮷\n[00:01.000]Today, Yoshi", LyricsRenderer.renderText(source, hidden))
    }

    @Test
    fun reversedTranslationStaysWithItsVocalPartEvenWhenNoReadingCanBeGenerated() {
        val source = """
            [00:01.00]v1:今日は
            [00:01.00]v2:今日は
            [00:01.00]v1:第一声部
            [00:01.00]v2:old
            [00:01.00]v1:kyou wa
            [00:01.00]v2:第二声部
        """.trimIndent()
        val hidden = config.copy(format = LyricsFormat.ENHANCED_LRC, showRomanization = false)
        val missing = LyricsReadingProvider { _, _, _ -> emptyList() }
        val expected = """
            [00:01.000]v1:今日は
            [00:01.000]v1:第一声部
            [00:01.000]v2:今日は
            [00:01.000]v2:第二声部
        """.trimIndent()
        assertEquals(expected, LyricsRenderer.renderText(source, hidden, readings = missing))
        assertEquals(expected, LyricsRenderer.renderText(source, hidden))
        val disabled = hidden.copy(annotation = AnnotationOptions())
        assertEquals(expected, LyricsRenderer.renderText(source, disabled, readings = provider))
    }

    @Test
    fun matchHonorsEachPolicyAndPreservesTranslation() {
        val source = "[00:01.00]今日は\n[00:01.00]old\n[00:01.00]今天\n[00:02.00]今日は"
        fun render(policy: AnnotationPolicy) = LyricsRenderer.renderText(
            source, config.copy(annotation = options.copy(policy = policy)), readings = provider
        )
        assertEquals(source, render(AnnotationPolicy.MISSING))
        val filled = "$source\n[00:02.000]kyō wa"
        assertEquals(filled, render(AnnotationPolicy.FILL))
        assertEquals(filled.replace("[00:01.00]old", "[00:01.000]kyō wa"), render(AnnotationPolicy.REPLACE))
    }

    @Test
    fun failedOrMissingDictionariesPreserveRawLyricsWithoutSwallowingCancellation() {
        val missing = LyricsReadingProvider { _, _, _ -> emptyList() }
        assertEquals(raw, LyricsRenderer.renderText(raw, config, readings = missing))
        val broken = LyricsReadingProvider { _, _, _ -> error("bad dictionary") }
        assertEquals(raw, LyricsRenderer.renderText(raw, config, readings = broken))
        val cancelled = LyricsReadingProvider { _, _, _ -> throw CancellationException() }
        assertThrows(CancellationException::class.java) {
            LyricsRenderer.renderText(raw, config, readings = cancelled)
        }
    }
}
