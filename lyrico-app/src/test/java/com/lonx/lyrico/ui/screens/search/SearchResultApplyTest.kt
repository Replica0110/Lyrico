package com.lonx.lyrico.ui.screens.search

import com.lonx.audiotag.model.AudioTagData
import com.lonx.lyrico.data.lyrics.AnnotationOptions
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.LyricsPayloadType
import com.lonx.lyrico.data.lyrics.LyricsReadingProvider
import com.lonx.lyrico.data.lyrics.LyricsRenderConfig
import com.lonx.lyrico.data.lyrics.LyricsResult
import com.lonx.lyrico.data.metadata.MetadataApplyPolicy
import com.lonx.lyrico.data.metadata.MetadataFieldTarget.LYRICS
import com.lonx.lyrico.data.metadata.MetadataFieldTarget.TITLE
import com.lonx.lyrico.data.metadata.MetadataWriteMode
import com.lonx.lyrico.data.plugin.GlobalFieldProcessSettings
import com.lonx.lyrico.data.song.search.SongSearchResult
import com.lonx.lyrico.data.text.ConversionMode
import com.lonx.lyrico.domain.metadata.SearchResultApplier
import com.lonx.lyrico.domain.plugin.PluginFieldPostProcessor
import com.lonx.lyrico.phonetics.ReadingToken
import com.lonx.lyrico.ui.UiMessage
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class SearchResultApplyTest {
    private val song = SongSearchResult(
        id = "track", pluginId = "source", pluginName = "Source",
        fields = mapOf("title" to "Title", "lyrics" to "[00:01.00]空"),
    )
    private val both = setOf(TITLE, LYRICS)

    @Test
    fun changingConversionAfterSearchRestoresInlineLyricsAndAppliesTheExactPreview() {
        val raw = "[00:01.00]臺灣\r\n[00:02.00]音樂\r\n"
        val mode = ConversionMode.TRADITIONAL_TO_SIMPLIFIED
        val processor = PluginFieldPostProcessor(GlobalFieldProcessSettings(scriptConversion = mode))
        val result = song.copy(fields = mapOf("title" to "音樂", "lyrics" to raw)).processMetadata(processor)
        assertEquals("音乐", result.title)
        assertEquals(raw, result.fields["lyrics"])

        val config = LyricsRenderConfig(
            format = LyricsFormat.PLAIN_LRC, showRomanization = true, removeEmptyLines = false
        )
        val readings = LyricsReadingProvider { _, _, _ -> error("Unexpected dictionary access") }
        val input = LyricsUiState(song = result)
        val converted = input.renderPreview(config.copy(conversionMode = mode), readings)
        assertEquals("[00:01.000]台湾\n[00:02.000]音乐", converted.content)
        val restored = input.renderPreview(config, readings)
        assertEquals(raw, restored.content)
        val selection = requireNotNull(result.applySelection(both, restored))
        val applied = SearchResultApplier.applyFields(
            current = AudioTagData(),
            fields = selection.normalizedFields(),
            policy = MetadataApplyPolicy(selection.applyTargets.associateWith { MetadataWriteMode.OVERWRITE })
        )
        assertEquals(result.title, applied.title)
        assertEquals(restored.content, applied.lyrics)
    }

    @Test
    fun fetchedLyricsTakePriorityAndApplyingDoesNotRunAnnotationAgain() {
        val source = LyricsResult(
            emptyMap(), emptyList(), null, null, payloadType = LyricsPayloadType.RAW_PLAIN_LRC,
            rawPlainLrc = "[00:01.00]今日"
        )
        val config = LyricsRenderConfig(
            format = LyricsFormat.PLAIN_LRC, showRomanization = true, annotation = AnnotationOptions(enabled = true)
        )
        val calls = mutableListOf<String>()
        val readings = LyricsReadingProvider { _, text, _ ->
            calls.add(text)
            listOf(ReadingToken(0, 2, text, "キョウ"))
        }
        val input = LyricsUiState(song = song, lyricsResult = source, songLanguage = "ja")
        assertNull(input.copy(isLoading = true).renderPreview(config, readings).content)
        val preview = input.renderPreview(config, readings)
        val selection = requireNotNull(song.applySelection(setOf(LYRICS), preview))
        assertEquals("[00:01.00]今日\n[00:01.000]kyō", preview.content)
        assertEquals(preview.content, selection.normalizedFields()["lyrics"])
        assertEquals(listOf("今日"), calls)
    }

    @Test
    fun invalidInlineLyricsCannotStopTheNextPreviewOrReviveRawInput() {
        val malformed = song.copy(fields = song.fields + ("lyrics" to "<tt><body>"))
        val config = LyricsRenderConfig(
            format = LyricsFormat.PLAIN_LRC, showRomanization = true, annotation = AnnotationOptions(enabled = true)
        )
        val cancelled = LyricsReadingProvider { _, _, _ -> throw CancellationException() }
        val failed = LyricsUiState(song = malformed).renderPreview(config, cancelled)
        assertNotNull(failed.error)
        assertNull(failed.content)
        assertEquals(setOf(TITLE), malformed.applySelection(both, failed)?.applyTargets)
        val next = LyricsUiState(song = song, songLanguage = "ja")
        assertThrows(CancellationException::class.java) { next.renderPreview(config, cancelled) }
    }

    @Test
    fun selectedLyricsWaitForTheCurrentCandidate() {
        for (state in listOf(
            LyricsUiState(),
            LyricsUiState(song = song, isLoading = true),
            LyricsUiState(song = song.copy(id = "other"), content = "previous"),
            LyricsUiState(song = song.copy(pluginId = "other"), content = "previous"),
        )) {
            val preview = state.forCandidate(song, supportsLyrics = true)
            assertNull(song.applySelection(both, preview))
            val metadata = requireNotNull(song.applySelection(setOf(TITLE), preview))
            assertEquals(mapOf("title" to "Title"), metadata.normalizedFields())
            assertNull(metadata.lyrics)
        }
    }

    @Test
    fun emptyOrFailedRenderingNeverRestoresInlineLyrics() {
        for (preview in listOf(
            LyricsUiState(song = song, content = "  "),
            LyricsUiState(song = song, error = UiMessage.DynamicString("failed")),
            LyricsUiState(song = song, isLoading = true).forCandidate(song, supportsLyrics = false),
        )) {
            assertNull(song.applySelection(setOf(LYRICS), preview))
            val result = requireNotNull(song.applySelection(both, preview))
            assertEquals(setOf(TITLE), result.applyTargets)
            assertNull(result.lyrics)
            assertFalse("lyrics" in result.normalizedFields())
            assertFalse("lyrics" in result.copy(fields = song.fields).normalizedFields())
        }
    }

    @Test
    fun onlySelectedRenderedLyricsReachTheEditor() {
        val text = "[00:01.00]空\n[00:01.00]sora"
        val preview = LyricsUiState(song = song, content = text).forCandidate(song, supportsLyrics = true)
        for (targets in listOf(setOf(LYRICS), both)) {
            val result = requireNotNull(song.applySelection(targets, preview))
            assertEquals(text, result.lyrics)
            assertEquals(targets, result.applyTargets)
            assertFalse("lyrics" in result.fields)
        }
        assertNull(song.applySelection(setOf(TITLE), preview)?.lyrics)
        assertNull(song.applySelection(emptySet(), preview))
    }
}
