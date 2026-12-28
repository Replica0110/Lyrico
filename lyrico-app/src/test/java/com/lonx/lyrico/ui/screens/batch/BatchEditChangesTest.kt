package com.lonx.lyrico.ui.screens.batch

import com.lonx.audiotag.model.CustomTagField
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.db.dao.SongMetadataRow
import com.lonx.lyrico.data.editfield.EditFieldRegistry
import com.lonx.lyrico.worker.processor.EditTagsCustomField
import com.lonx.lyrico.worker.processor.EditTagsTaskConfig
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BatchEditChangesTest {
    private val song = SongMetadataRow(
        song = SongListRow(
            id = 1, folderId = 1, mediaId = 1, source = "MEDIA_STORE", uri = "song",
            filePath = "/music/song.flac", fileName = "song.flac", fileSize = 0, fileExtension = "FLAC",
            title = "Original title", artist = "Original artist", albumArtist = null, album = null,
            discNumber = null, trackerNumber = null, genre = null, date = null,
            durationMilliseconds = 0, bitrate = 0, sampleRate = 0, channels = 0,
            fileLastModified = 0, fileAdded = 0, titleGroupKey = "#", artistGroupKey = "#", albumGroupKey = "#"
        ),
        composer = null, lyricist = null, comment = null, language = null, copyright = null,
        rating = 80, replayGainTrackGain = null, replayGainTrackPeak = null,
        replayGainAlbumGain = null, replayGainAlbumPeak = null, replayGainReferenceLoudness = null,
        hasLyrics = true, dbUpdateTime = 0
    )
    private val lyrics = "[00:01.00]Line"

    @Test
    fun displayNameChangesPreviewLabelWhileTaskKeepsOriginalKey() {
        val key = "A91A0BCE-DCAC-3205-8810-C49F51430E2A"
        val edits = BatchEditChanges(
            BatchEditUiState(customFields = listOf(CustomTagField(key, "NEW-123"))),
            setOf(EditFieldRegistry.customTagCode(key)),
            mapOf(key to "番号"),
        )
        val change = edits.previewChanges(song, mapOf(key to "OLD-123")).single()
        assertEquals("番号", change.customLabel)
        assertEquals("OLD-123", change.oldValue)
        assertEquals("NEW-123", change.newValue)
        assertEquals(listOf(EditTagsCustomField(key, "NEW-123")), edits.taskConfig.customFields)
    }

    @Test
    fun hiddenEditsAreAbsentFromPreviewAndSerializedTask() {
        val edits = BatchEditChanges(
            BatchEditUiState(
                title = "Hidden title",
                artist = "Hidden artist",
                rating = 0,
                ratingModified = true,
                coverUri = "content://cover",
                removeCover = true,
                lyricsOffset = 1000,
                replayGainTrackGain = "",
                customFields = listOf(CustomTagField("MOOD", "Happy")),
            ),
            emptySet(),
        )

        assertTrue(edits.previewChanges(song, emptyMap(), lyrics).isEmpty())
        val config = edits.taskConfig
        assertEquals(EditTagsTaskConfig(), config)
        val json = Json.encodeToString(EditTagsTaskConfig.serializer(), config)
        assertEquals(EditTagsTaskConfig(), Json.decodeFromString<EditTagsTaskConfig>(json))
    }

    @Test
    fun visibleTextFieldsPreserveTheirTaskMappingAndPreviewOrder() {
        val edits = BatchEditChanges(
            BatchEditUiState(
                title = "title", artist = "artist", albumArtist = "album artist", album = "album",
                date = "2026", language = "eng", genre = "genre", trackNumber = "2/10", discNumber = "3",
                composer = "composer", lyricist = "lyricist", copyright = "copyright", comment = "comment",
                lyrics = "lyrics", replayGainTrackGain = "-5 dB", replayGainTrackPeak = "0.8",
                replayGainAlbumGain = "-6 dB", replayGainAlbumPeak = "0.9", replayGainReferenceLoudness = "89 dB",
            ),
            EditFieldRegistry.knownCodes,
        )
        val expected = EditTagsTaskConfig(
            title = "title", artist = "artist", albumArtist = "album artist", album = "album",
            date = "2026", language = "eng", genre = "genre", trackNumber = "2/10", discNumber = "3",
            composer = "composer", lyricist = "lyricist", copyright = "copyright", comment = "comment",
            lyrics = "lyrics", replayGainTrackGain = "-5 dB", replayGainTrackPeak = "0.8",
            replayGainAlbumGain = "-6 dB", replayGainAlbumPeak = "0.9", replayGainReferenceLoudness = "89 dB",
        )

        assertEquals(expected, edits.taskConfig)
        assertEquals(
            listOf("title", "artist", "album artist", "album", "2026", "eng", "genre", "2/10", "3",
                "composer", "lyricist", "copyright", "comment", "lyrics", "-5 dB", "0.8", "-6 dB", "0.9", "89 dB"),
            edits.previewChanges(song, emptyMap(), lyrics).map { it.newValue },
        )
    }

    @Test
    fun clearingVisibleTextAndRatingRemainsAnEditWhileKeepIsSkipped() {
        val edits = BatchEditChanges(
            BatchEditUiState(title = "", rating = 0, ratingModified = true),
            setOf("title", "artist", "rating"),
        )

        val preview = edits.previewChanges(song, emptyMap(), lyrics)
        assertEquals(listOf(BatchEditField.TITLE.labelResId, BatchEditField.RATING.labelResId), preview.map { it.labelResId })
        assertEquals(listOf("", "0"), preview.map { it.newValue })
        val config = edits.taskConfig
        assertEquals("", config.title)
        assertEquals(EditTagsTaskConfig.KEEP_VALUE, config.artist)
        assertEquals(0, config.rating)
        assertTrue(config.ratingModified)
    }

    @Test
    fun coverSelectionAndRemovalKeepTheirExistingPriority() {
        val draft = BatchEditUiState(coverUri = "content://cover", removeCover = true)
        val edits = BatchEditChanges(draft, setOf("picture"))

        assertEquals("<remove_cover>", edits.previewChanges(song, emptyMap(), lyrics).single().newValue)
        assertEquals("content://cover", edits.taskConfig.coverUri)
        assertTrue(edits.taskConfig.removeCover)

        val hidden = BatchEditChanges(draft, emptySet()).taskConfig
        assertNull(hidden.coverUri)
        assertFalse(hidden.removeCover)
        val selection = BatchEditChanges(draft.copy(removeCover = false), setOf("picture"))
        assertEquals("content://cover", selection.previewChanges(song, emptyMap()).single().newValue)
    }

    @Test
    fun lateOffsetStepCannotChangeTheDraftDuringSave() {
        val draft = BatchEditUiState().withLyricsOffset(300L)
        val edits = BatchEditChanges(draft, setOf("lyrics_offset"))
        val saving = edits.state.copy(isSaving = true)
        val afterStep = saving.withLyricsOffset(400L)

        assertEquals("300", edits.taskConfig.lyricsOffset)
        assertEquals(saving, afterStep)
        assertEquals(400L, afterStep.copy(isSaving = false).withLyricsOffset(400L).lyricsOffset)
    }

    @Test
    fun offsetKeepsTaskStringContractAndOnlyPreviewsSongsWithLyrics() {
        val edits = BatchEditChanges(BatchEditUiState(lyricsOffset = 1000), setOf("lyrics_offset"))

        assertEquals("1000", edits.taskConfig.lyricsOffset)
        val preview = edits.previewChanges(song, emptyMap(), lyrics).single()
        assertEquals(R.string.label_lyrics_offset, preview.labelResId)
        assertEquals("[00:02.000]Line", preview.newValue)
        assertTrue(edits.previewChanges(song.copy(hasLyrics = false), emptyMap()).isEmpty())
        assertEquals("", BatchEditChanges(BatchEditUiState(), setOf("lyrics_offset")).taskConfig.lyricsOffset)
        assertEquals("", BatchEditChanges(BatchEditUiState(lyricsOffset = -1000), emptySet()).taskConfig.lyricsOffset)
    }

    @Test
    fun offsetFollowsTheReplacementEvenWhenTheSongHasNoLyrics() {
        val replacement = "[00:05.00]New"
        val edits = BatchEditChanges(
            BatchEditUiState(lyrics = replacement, lyricsOffset = -500),
            setOf("lyrics", "lyrics_offset"),
        )
        val config = Json.decodeFromString<EditTagsTaskConfig>(Json.encodeToString(edits.taskConfig))
        for (original in listOf(lyrics, "", null)) {
            val row = song.copy(hasLyrics = original != null)
            val preview = edits.previewChanges(row, emptyMap(), original)
            assertEquals(2, edits.previewChangeCount(row.hasLyrics))
            assertEquals(
                listOf(
                    BatchEditPreviewChange(BatchEditField.LYRICS.labelResId, null, original.orEmpty(), replacement),
                    BatchEditPreviewChange(R.string.label_lyrics_offset, null, replacement, "[00:04.500]New"),
                ),
                preview,
            )
            assertEquals(preview.last().newValue, config.lyricsEdit.applyTo(original))
        }
    }

    @Test
    fun clearingLyricsLeavesNothingToShift() {
        val edits = BatchEditChanges(
            BatchEditUiState(lyrics = "", lyricsOffset = 1000),
            setOf("lyrics", "lyrics_offset"),
        )
        assertEquals(1, edits.previewChangeCount(song.hasLyrics))
        val clear = edits.previewChanges(song, emptyMap(), lyrics).single()
        assertEquals(BatchEditPreviewChange(BatchEditField.LYRICS.labelResId, null, lyrics, ""), clear)
        assertEquals("", edits.taskConfig.lyricsEdit.applyTo(lyrics))
    }

    @Test
    fun hiddenLyricsAndOffsetAreFilteredIndependentlyBeforePreviewAndSave() {
        val draft = BatchEditUiState(lyrics = "[00:05.00]New", lyricsOffset = 1000)
        val offsetOnly = BatchEditChanges(draft, setOf("lyrics_offset"))
        assertEquals(0, offsetOnly.previewChangeCount(hasLyrics = false))
        assertNull(offsetOnly.taskConfig.lyricsEdit.applyTo(null))
        assertEquals(1, offsetOnly.previewChangeCount(song.hasLyrics))
        val shifted = offsetOnly.previewChanges(song, emptyMap(), lyrics).single()
        assertEquals(BatchEditPreviewChange(R.string.label_lyrics_offset, null, lyrics, "[00:02.000]Line"), shifted)
        assertEquals(shifted.newValue, offsetOnly.taskConfig.lyricsEdit.applyTo(lyrics))

        val replaceOnly = BatchEditChanges(draft, setOf("lyrics"))
        assertEquals(1, replaceOnly.previewChangeCount(song.hasLyrics))
        val replaced = replaceOnly.previewChanges(song, emptyMap(), lyrics).single()
        assertEquals(BatchEditPreviewChange(BatchEditField.LYRICS.labelResId, null, lyrics, draft.lyrics), replaced)
        assertEquals(replaced.newValue, replaceOnly.taskConfig.lyricsEdit.applyTo(lyrics))
    }

    @Test
    fun customFieldsKeepVisibilityRawKeyDeduplicationAndClearSemantics() {
        val edits = BatchEditChanges(
            BatchEditUiState(
                customFields = listOf(
                    CustomTagField("MOOD", ""),
                    CustomTagField("MOOD", "Discard duplicate"),
                    CustomTagField("mood", "Distinct raw key"),
                    CustomTagField("HIDDEN", "Hidden"),
                    CustomTagField("KEEP", EditTagsTaskConfig.KEEP_VALUE),
                    CustomTagField("", "Blank key"),
                ),
            ),
            setOf("MOOD", "KEEP", "").map(EditFieldRegistry::customTagCode).toSet(),
        )

        val expected = listOf(EditTagsCustomField("MOOD", ""), EditTagsCustomField("mood", "Distinct raw key"))
        assertEquals(expected, edits.taskConfig.customFields)
        val preview = edits.previewChanges(song, mapOf("MOOD" to "Calm"))
        assertEquals(expected.map { it.key }, preview.map { it.customLabel })
        assertEquals(expected.map { it.value }, preview.map { it.newValue })
        assertEquals(listOf("Calm", "Calm"), preview.map { it.oldValue })
    }

    @Test
    fun changingVisibilityDoesNotEraseTheOriginalDraft() {
        val draft = BatchEditUiState(title = "New title", replayGainTrackGain = "")
        val hidden = BatchEditChanges(draft, emptySet())
        val visible = BatchEditChanges(draft, setOf("title", "track_gain"))

        assertEquals(EditTagsTaskConfig.KEEP_VALUE, hidden.taskConfig.title)
        assertEquals("New title", visible.taskConfig.title)
        assertEquals("", visible.taskConfig.replayGainTrackGain)
        assertEquals("New title", draft.title)
        assertEquals("", draft.replayGainTrackGain)
    }
}
