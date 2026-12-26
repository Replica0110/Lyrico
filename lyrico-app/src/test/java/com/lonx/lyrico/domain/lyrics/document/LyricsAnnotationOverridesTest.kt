package com.lonx.lyrico.domain.lyrics.document

import com.lonx.lyrico.data.lyrics.AnnotationOptions
import com.lonx.lyrico.data.lyrics.AnnotationOutput
import com.lonx.lyrico.data.lyrics.AnnotationPolicy
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.document.LyricsDocument
import com.lonx.lyrico.data.lyrics.document.LyricsDocumentLine
import com.lonx.lyrico.data.lyrics.document.LyricsDocumentRubySyllable
import com.lonx.lyrico.data.lyrics.document.LyricsDocumentWord
import com.lonx.lyrico.data.lyrics.document.LyricsTrack
import com.lonx.lyrico.data.lyrics.document.LyricsTrackType
import com.lonx.lyrico.phonetics.ReadingToken
import org.junit.Assert.assertEquals
import org.junit.Test

class LyricsAnnotationOverridesTest {
    @Test
    fun songOverridesTakePrecedenceOverRubyOnlyAtTheMatchedCantoneseWord() {
        val words = listOf(
            LyricsDocumentWord(1000, 1200, "銀", listOf(LyricsDocumentRubySyllable(1000, 1200, "ngan4"))),
            LyricsDocumentWord(1200, 1400, "行", listOf(LyricsDocumentRubySyllable(1200, 1400, "haang4"))),
            LyricsDocumentWord(1400, 1600, "行", listOf(LyricsDocumentRubySyllable(1400, 1600, "hang4"))),
        )
        val line = LyricsDocumentLine(startMs = 1000, endMs = 1600, words = words)
        val source = LyricsDocument(tracks = listOf(LyricsTrack(LyricsTrackType.Original, lines = listOf(line))))
        val phrase = mapOf("銀行" to "ngan4 hong4")
        val character = mapOf("行" to "hong4")

        fun fill(song: Map<String, String>, global: Map<String, String>): String {
            val options = AnnotationOptions(
                enabled = true, policy = AnnotationPolicy.FILL, output = AnnotationOutput.BOTH,
                cantoneseOverrides = global, songOverrides = song,
            )
            val filled = source.annotateLyrics(options, LyricsFormat.TTML, "yue") { _, _, overrides ->
                assertEquals(phrase + character, overrides)
                listOf(
                    ReadingToken(0, 1, "銀", "ngan4", overrideWord = "銀行"),
                    ReadingToken(1, 2, "行", "hong4", overrideWord = "銀行"),
                    ReadingToken(2, 3, "行", "hong4", overrideWord = "行"),
                )
            }
            val reread = TtmlParser.parse(TtmlWriter.write(filled))
            assertEquals(words.map { it.ruby }, reread.tracks.first().lines.single().words.map { it.ruby })
            val reading = reread.tracks.single { it.type == LyricsTrackType.Romanization }.lines.single()
            assertEquals(listOf(1000L, 1200L, 1400L), reading.words.map { it.startMs })
            return reading.visibleText()
        }

        assertEquals("ngan4 hong4 hang4", fill(song = phrase, global = character))
        assertEquals("ngan4 haang4 hong4", fill(song = character, global = phrase))
    }
}
