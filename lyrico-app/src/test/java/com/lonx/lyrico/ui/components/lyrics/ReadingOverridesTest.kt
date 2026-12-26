package com.lonx.lyrico.ui.components.lyrics

import com.lonx.lyrico.data.lyrics.AnnotationLanguage
import com.lonx.lyrico.data.lyrics.AnnotationOptions
import com.lonx.lyrico.data.lyrics.AnnotationOutput
import com.lonx.lyrico.data.lyrics.AnnotationPolicy
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.LyricsFormatConfig
import com.lonx.lyrico.data.lyrics.LyricsOperation
import com.lonx.lyrico.phonetics.PhoneticLanguage.CANTONESE
import com.lonx.lyrico.phonetics.PhoneticLanguage.JAPANESE
import com.lonx.lyrico.ui.lyrics.AnnotationDraft
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingOverridesTest {
    @Test
    fun validatesKanaAndOneTonedSyllablePerCodePoint() {
        assertEquals("そら", normalizeReading(JAPANESE, "宇宙", " そら "))
        assertEquals("スーパー", normalizeReading(JAPANESE, "超", "スーパー"))
        assertNull(normalizeReading(JAPANESE, "宇宙", "sora"))
        assertNull(normalizeReading(JAPANESE, " ", "そら"))
        assertEquals("ngan4 hong4", normalizeReading(CANTONESE, "銀行", " NGAN4   hong4 "))
        assertEquals("gat1", normalizeReading(CANTONESE, "𠮷", "gat1"))
        assertNull(normalizeReading(CANTONESE, "銀行", "hong4"))
        assertNull(normalizeReading(CANTONESE, "銀行", "ngan hong"))
        assertNull(normalizeReading(CANTONESE, "銀行", "ngan4 hong7"))
    }

    @Test
    fun explicitSongOperationUsesDefaultsEvenIfAutomaticMatchingIsOff() {
        val defaults = AnnotationOptions(japaneseOverrides = mapOf("宇宙" to "うちゅう"))
        val draft = AnnotationDraft(defaults, singleSong = true, detected = JAPANESE)
        assertTrue(draft.canConfirm)
        draft.setReadings(mapOf("宇宙" to "そら"))
        draft.selectLanguage(AnnotationLanguage.JAPANESE)
        assertEquals("そら", draft.options.songOverrides["宇宙"])
        assertEquals("うちゅう", draft.options.japaneseOverrides["宇宙"])
        assertTrue(draft.options.enabled)
        assertFalse(defaults.enabled)
        assertTrue(defaults.songOverrides.isEmpty())
        assertTrue(Json.decodeFromString<AnnotationOptions>(Json.encodeToString(draft.options)).songOverrides.isEmpty())
        draft.selectLanguage(AnnotationLanguage.CANTONESE)
        assertTrue(draft.options.songOverrides.isEmpty())
        assertTrue(draft.canConfirm)
    }

    @Test
    fun ttmlOutputChoiceAppliesOnlyToTtmlOrMixedBatches() {
        for (format in LyricsFormat.entries) {
            val draft = AnnotationDraft(AnnotationOptions(), singleSong = true, sourceFormat = format)
            assertEquals(format == LyricsFormat.TTML, draft.showOutputChoice)
        }
        assertTrue(AnnotationDraft(AnnotationOptions(), singleSong = false).showOutputChoice)
    }

    @Test
    fun ambiguousSongNeedsLanguageUntilManuallySelected() {
        val song = AnnotationDraft(AnnotationOptions(), singleSong = true)
        assertFalse(song.canConfirm)
        song.selectLanguage(AnnotationLanguage.CANTONESE)
        assertTrue(song.canConfirm)
        song.selectLanguage(AnnotationLanguage.AUTO)
        assertFalse(song.canConfirm)
        song.selectLanguage(AnnotationLanguage.JAPANESE)
        assertTrue(song.canConfirm)
    }

    @Test
    fun batchAcceptsAutoDetectionAndBothLanguages() {
        val batch = AnnotationDraft(AnnotationOptions(), singleSong = false)
        assertTrue(batch.canConfirm)
        batch.selectLanguage(AnnotationLanguage.JAPANESE)
        assertTrue(batch.canConfirm)
        batch.selectLanguage(AnnotationLanguage.CANTONESE)
        assertTrue(batch.canConfirm)
        batch.selectPolicy(AnnotationPolicy.FILL)
        batch.selectOutput(AnnotationOutput.BOTH)
        val config = LyricsFormatConfig(
            concurrency = 3,
            formatLineOrder = false,
            operation = LyricsOperation.ANNOTATE,
            annotation = batch.options,
        )
        val restored = Json.decodeFromString<LyricsFormatConfig>(Json.encodeToString(config)).processingOptions()
        assertTrue(restored.hasOperation())
        assertEquals(batch.options, restored.annotation)
        assertTrue(LyricsOperation.ANNOTATE in organizationOperations)
        assertFalse(LyricsOperation.CONVERT in organizationOperations)
    }
}
