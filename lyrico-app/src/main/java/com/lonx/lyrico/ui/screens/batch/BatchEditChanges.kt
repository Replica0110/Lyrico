package com.lonx.lyrico.ui.screens.batch

import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.dao.SongMetadataRow
import com.lonx.lyrico.data.editfield.CustomTagKey
import com.lonx.lyrico.data.editfield.EditFieldRegistry
import com.lonx.lyrico.worker.processor.EditTagsCustomField
import com.lonx.lyrico.worker.processor.EditTagsTaskConfig
import java.util.Locale


/** 预览和提交使用同一份按字段可见性过滤的编辑快照。 */
internal class BatchEditChanges(
    draft: BatchEditUiState,
    visibleFieldCodes: Set<String>,
    private val customTagNames: Map<String, String> = emptyMap(),
) {
    val state: BatchEditUiState = draft.filterHiddenEditFields(visibleFieldCodes)
    private val customFields = state.customFields.filter { it.key.isNotBlank() }
    val taskConfig = buildTaskConfig()

    private val textChanges = BatchEditField.entries.filter {
        it.isText && it.readDraftValue(state) != EditTagsTaskConfig.KEEP_VALUE
    }
    private val coverChanged = state.removeCover || state.coverUri != null
    private val lyricsEdit = taskConfig.lyricsEdit
    val needsLyrics = BatchEditField.LYRICS in textChanges || state.lyricsOffset != 0L

    fun previewChangeCount(hasLyrics: Boolean): Int {
        var count = textChanges.size + customFields.size
        if (state.ratingModified) count++
        if (coverChanged) count++
        if (lyricsEdit.hasOffset(hasLyrics)) count++
        return count
    }

    fun previewChanges(
        row: SongMetadataRow,
        customTagValues: Map<String, String>,
        lyrics: String? = null
    ): List<BatchEditPreviewChange> {
        return buildList {
            textChanges.forEach { field ->
                add(
                    BatchEditPreviewChange(
                        labelResId = field.labelResId,
                        customLabel = null,
                        oldValue = field.readSongValue(row, lyrics),
                        newValue = field.readDraftValue(state)
                    )
                )
            }

            if (state.ratingModified) {
                add(
                    BatchEditPreviewChange(
                        labelResId = BatchEditField.RATING.labelResId,
                        customLabel = null,
                        oldValue = row.rating?.toString().orEmpty(),
                        newValue = state.rating.toString()
                    )
                )
            }

            if (coverChanged) {
                add(
                    BatchEditPreviewChange(
                        labelResId = BatchEditField.COVER.labelResId,
                        customLabel = null,
                        oldValue = "<current_cover>",
                        newValue = if (state.removeCover) "<remove_cover>" else state.coverUri?.toString().orEmpty()
                    )
                )
            }

            if (lyricsEdit.hasOffset(lyrics != null)) {
                add(
                    BatchEditPreviewChange(
                        labelResId = R.string.label_lyrics_offset,
                        customLabel = null,
                        oldValue = lyricsEdit.beforeOffset(lyrics).orEmpty(),
                        newValue = lyricsEdit.applyTo(lyrics).orEmpty()
                    )
                )
            }

            customFields.forEach { field ->
                add(
                    BatchEditPreviewChange(
                        labelResId = null,
                        customLabel = customTagNames[CustomTagKey.normalize(field.key)]?.ifBlank { field.key } ?: field.key,
                        oldValue = customTagValues[CustomTagKey.normalize(field.key)].orEmpty(),
                        newValue = field.value
                    )
                )
            }
        }
    }

    private fun buildTaskConfig(): EditTagsTaskConfig = with(state) {
        EditTagsTaskConfig(
            title = title,
            artist = artist,
            albumArtist = albumArtist,
            album = album,
            date = date,
            language = language,
            genre = genre,
            trackNumber = trackNumber,
            discNumber = discNumber,
            composer = composer,
            lyricist = lyricist,
            copyright = copyright,
            comment = comment,
            lyrics = lyrics,
            rating = rating,
            ratingModified = ratingModified,
            coverUri = coverUri?.toString(),
            removeCover = removeCover,
            lyricsOffset = lyricsOffsetForTask,
            replayGainTrackGain = replayGainTrackGain,
            replayGainTrackPeak = replayGainTrackPeak,
            replayGainAlbumGain = replayGainAlbumGain,
            replayGainAlbumPeak = replayGainAlbumPeak,
            replayGainReferenceLoudness = replayGainReferenceLoudness,
            customFields = this@BatchEditChanges.customFields
                .map { EditTagsCustomField(key = it.key, value = it.value) }
        )
    }

    private fun BatchEditUiState.filterHiddenEditFields(
        visibleFieldCodes: Set<String>,
    ): BatchEditUiState {
        val keep = EditTagsTaskConfig.KEEP_VALUE
        fun visible(code: String): Boolean = code in visibleFieldCodes

        // 封面、评级、歌词偏移由专用控件维护，按各自的可见开关回落。
        var state = copy(
            rating = if (visible(BatchEditField.RATING.code)) rating else 0,
            ratingModified = visible(BatchEditField.RATING.code) && ratingModified,
            coverUri = if (visible(BatchEditField.COVER.code)) coverUri else null,
            removeCover = visible(BatchEditField.COVER.code) && removeCover,
            lyricsOffset = if (visible(LYRICS_OFFSET_CODE)) lyricsOffset else 0L,
            customFields = customFields
                .filter {
                    visible(EditFieldRegistry.customTagCode(it.key.uppercase(Locale.ROOT))) &&
                        it.value != keep
                }
                .distinctBy { it.key },
        )

        BatchEditField.entries
            .filter { it.isText }
            .forEach { field ->
                if (!visible(field.code)) state = state.withDraftValue(field, keep)
            }

        return state
    }

    private companion object {
        const val LYRICS_OFFSET_CODE = "lyrics_offset"
    }
}
