package com.lonx.lyrico.domain.lyrics

import com.lonx.lyrico.data.lyrics.AnnotationLanguage
import com.lonx.lyrico.data.lyrics.AnnotationOptions
import com.lonx.lyrico.data.lyrics.AnnotationPolicy
import com.lonx.lyrico.data.lyrics.BuiltInReadings
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.LyricsLine
import com.lonx.lyrico.data.lyrics.LyricsProcessingOptions
import com.lonx.lyrico.data.lyrics.LyricsReadingProvider
import com.lonx.lyrico.data.lyrics.LyricsRenderConfig
import com.lonx.lyrico.data.lyrics.LyricsResult
import com.lonx.lyrico.data.lyrics.LyricsWord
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
