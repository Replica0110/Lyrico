package com.lonx.lyrico.domain.lyrics

import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.LyricsRenderConfig
import com.lonx.lyrico.data.lyrics.LyricsPayloadType
import com.lonx.lyrico.data.lyrics.LyricsResult
import com.lonx.lyrico.data.plugin.FieldProcessRule
import com.lonx.lyrico.data.plugin.FieldScriptConversionMode
import com.lonx.lyrico.data.song.search.SongSearchResult
import com.lonx.lyrico.data.text.ConversionMode
import com.lonx.lyrico.plugin.source.PluginJsonParser
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PluginLyricsPipelineTest {
    private val parser = PluginJsonParser(Json)

    @Test
    fun `QQ live QRC romanization retains actual syllable boundaries in all timed formats`() {
        val fixture = requireNotNull(javaClass.getResource("/lyrics/qq-qrc-romanization.json")).readText()
        val input = requireNotNull(parser.parseLyrics(fixture))
        val romanization = requireNotNull(input.romanization).single()
        val starts = listOf(1547L, 1771L, 1924L, 2147L, 2312L)
        val ends = listOf(1770L, 1923L, 2147L, 2311L, 2698L)
        assertEquals(starts, romanization.words.map { it.start })
        assertEquals(ends, romanization.words.map { it.end })
        assertTrue(romanization.isWordByWord)
        assertFalse(requireNotNull(input.translated).single().isWordByWord)
        for (format in listOf(LyricsFormat.TTML, LyricsFormat.VERBATIM_LRC, LyricsFormat.ENHANCED_LRC)) {
            val output = LyricsRenderer.render(input, config(format))
            val decoded = requireNotNull(LyricsParser.parseOrNull(output)).romanization!!.single()
            assertEquals(format.name, starts, decoded.words.map { it.start })
            assertEquals(format.name, ends, decoded.words.map { it.end })
            assertEquals(romanization.words.map { it.text.trim() }, decoded.words.map { it.text.trim() })
        }
    }

    @Test
    fun `all declared raw payloads survive parsing processing and target encoding`() {
        val cases = listOf(
            RawCase("rawPlainLrc", "[00:01.00]原文", LyricsFormat.PLAIN_LRC),
            RawCase("rawVerbatimLrc", "[00:01.00]原[00:01.50]文[00:02.00]", LyricsFormat.VERBATIM_LRC),
            RawCase("rawEnhancedLrc", "[00:01.00]<00:01.00>原<00:01.50>文<00:02.00>", LyricsFormat.ENHANCED_LRC),
            RawCase("rawTtml", ttml("原文"), LyricsFormat.TTML),
            RawCase("rawMultiPersonEnhancedLrc", "[00:01.00]<00:01.00>原<00:01.50>文<00:02.00>", LyricsFormat.ENHANCED_LRC)
        )

        for (case in cases) {
            val input = JsonObject(mapOf("type" to JsonPrimitive(case.type), case.type to JsonPrimitive(case.raw)))
            val result = requireNotNull(parser.parseLyrics(input.toString()))
            val output = LyricsRenderer.render(result, config(case.target))
            val decoded = requireNotNull(LyricsParser.parseOrNull(output)) { "Cannot decode ${case.type}: $output" }

            assertEquals(case.type, "原文", decoded.original.single().words.joinToString("") { it.text })
            assertEquals(case.type, 1000L, decoded.original.single().start)
            assertTrue(case.type, result.original.isEmpty())
        }
    }

    @Test
    fun `structured words retain timing and optional tracks with or without an explicit type`() {
        val result = requireNotNull(parser.parseLyrics(STRUCTURED))
        val legacy = requireNotNull(parser.parseLyrics(STRUCTURED.replace("\"type\":\"structured\",", "")))
        assertEquals(LyricsPayloadType.STRUCTURED, result.payloadType)
        assertEquals(result, legacy)
        assertTrue(LyricsRenderer.render(legacy, config()).contains("你好"))

        val encoded = LyricsRenderer.render(result, config(LyricsFormat.TTML))
        val decoded = requireNotNull(LyricsParser.parseOrNull(encoded))
        assertEquals(listOf(1000L, 1500L), decoded.original.single().words.map { it.start })
        assertEquals("Hello", decoded.translated!!.single().words.joinToString("") { it.text })
        val romanization = requireNotNull(decoded.romanization).single()
        assertEquals(listOf("ni", "hao"), romanization.words.map { it.text.trim() })
        assertEquals(listOf(1000L, 1500L), romanization.words.map { it.start })
    }

    @Test
    fun `legacy string return is parsed and rendered as plain raw lyrics`() {
        val result = requireNotNull(parser.parseLyrics(JsonPrimitive("[00:01.00]旧歌词").toString()))

        assertEquals(LyricsPayloadType.RAW_PLAIN_LRC, result.payloadType)
        assertTrue(LyricsRenderer.render(result, config()).contains("旧歌词"))
    }

    @Test
    fun `missing or mismatched payloads are rejected`() {
        assertNull(parser.parseLyrics("""{"rawPlainLrc":"[00:01.00]not structured"}"""))
        assertNull(parser.parseLyrics("""{"type":"rawTtml","rawPlainLrc":"[00:01.00]different payload"}"""))
        assertNull(parser.parseLyrics("""{"type":"structured","original":[]}"""))
        assertNull(parser.parseLyrics("null"))
        assertNull(parser.parseLyrics("""{"notFound":true}"""))
    }

    @Test
    fun `API4 candidate metadata is enforced while legacy single results use the request song`() {
        val song = SongSearchResult(id = "song", pluginId = "plugin", pluginName = "Plugin", title = "Requested")
        val raw = JsonPrimitive("[00:01.00]歌词").toString()

        assertTrue(parser.parseLyricsCandidates(raw, "plugin", "Plugin", song, enforceApi4Contract = true).isEmpty())
        val legacy = parser.parseLyricsCandidates(raw, "plugin", "Plugin", song).single()
        assertEquals(song.id, legacy.song.id)
        assertEquals("Requested", legacy.song.title)
        assertTrue(LyricsRenderer.render(legacy.lyrics, config()).contains("歌词"))

        val declared = JsonObject(mapOf(
            "type" to JsonPrimitive("rawPlainLrc"),
            "rawPlainLrc" to JsonPrimitive("[00:01.00]歌词"),
            "tags" to JsonObject(mapOf("ti" to JsonPrimitive("Title"), "ar" to JsonPrimitive("Artist"),
                "al" to JsonPrimitive("Album"), "date" to JsonPrimitive("2026")))
        ))
        val loaded = parser.parseLyricsCandidates("[$declared]", "plugin", "Plugin", song, true).single()
        assertEquals(song.id, loaded.song.id)
        assertEquals("Title", loaded.song.title)
    }

    @Test
    fun `plain output uses a matching source before falling back according to translation visibility`() {
        val raw = LyricsResult(
            tags = emptyMap(), original = emptyList(), translated = null, romanization = null,
            payloadType = LyricsPayloadType.RAW_ENHANCED_LRC,
            rawTtml = ttml("ttml"), rawEnhancedLrc = "[00:01.00]<00:01.00>enhanced<00:02.00>",
            rawVerbatimLrc = "[00:01.00]verbatim[00:02.00]"
        )
        val matching = raw.copy(rawPlainLrc = "[00:01.00]plain")
        assertEquals("[00:01.00]plain", LyricsRenderer.render(matching, config()))
        assertEquals("[00:01.000]ttml", LyricsRenderer.render(raw, config()))
        assertEquals("[00:01.000]enhanced", LyricsRenderer.render(raw, config().copy(showTranslation = false)))
    }

    @Test
    fun `rerendering original results restores tracks and does not mutate cached input`() {
        val original = requireNotNull(parser.parseLyrics(STRUCTURED))
        val all = LyricsRenderer.render(original, config())
        val filtered = LyricsRenderer.render(original, config().copy(showTranslation = false, showRomanization = false))
        val restored = LyricsRenderer.render(original, config())

        assertTrue(all.contains("Hello"))
        assertFalse(filtered.contains("Hello"))
        assertEquals(all, restored)
        assertEquals("Hello", original.translated!!.single().words.single().text)
    }

    @Test
    fun `field conversion override is resolved once without callers clearing the render configuration`() {
        val raw = requireNotNull(parser.parseLyrics("""{"type":"structured","original":[[1000,2000,"臺灣"]]}"""))
        val encoded = LyricsRenderer.render(raw,
            config().copy(conversionMode = ConversionMode.SIMPLIFIED_TO_TRADITIONAL),
            fieldRule = FieldProcessRule(scriptConversion = FieldScriptConversionMode.SIMPLIFIED))

        assertTrue(encoded.contains("台湾"))
        assertEquals("臺灣", raw.original.single().words.single().text)
    }

    private fun config(format: LyricsFormat = LyricsFormat.PLAIN_LRC) = LyricsRenderConfig(
        format = format, showRomanization = true, showTranslation = true,
        removeEmptyLines = false, conversionMode = ConversionMode.NONE
    )

    private fun ttml(text: String) = """<tt xmlns="http://www.w3.org/ns/ttml"><body><div><p begin="1s" end="2s">$text</p></div></body></tt>"""

    private data class RawCase(val type: String, val raw: String, val target: LyricsFormat)

    private companion object {
        const val STRUCTURED = """{"type":"structured","original":[[1000,2000,[[1000,1500,"你"],[1500,2000,"好"]]]],"translated":[[1000,2000,"Hello"]],"romanization":[[1000,2000,[[1000,1500,"ni"],[1500,2000,"hao"]]]]}"""
    }
}
