package com.lonx.lyrico.ui.screens.search

import com.lonx.lyrico.data.metadata.MetadataFieldTarget.LYRICS
import com.lonx.lyrico.data.metadata.MetadataFieldTarget.TITLE
import com.lonx.lyrico.data.song.search.SongSearchResult
import com.lonx.lyrico.ui.UiMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class SearchResultApplyTest {
    private val song = SongSearchResult(
        id = "track", pluginId = "source", pluginName = "Source",
        fields = mapOf("title" to "Title", "lyrics" to "[00:01.00]空"),
    )
    private val both = setOf(TITLE, LYRICS)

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
