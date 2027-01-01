package com.lonx.lyrico.ui.screens.batch

import android.content.res.Resources
import androidx.annotation.StringRes
import com.lonx.lyrico.R
import com.lonx.lyrico.data.batch.BatchTaskStatus
import com.lonx.lyrico.data.db.entity.BatchTaskItemEntity
import com.lonx.lyrico.data.lyrics.LyricsOperation

internal fun BatchTaskItemEntity.detailSummary(resources: Resources, operation: LyricsOperation?): String {
    val path = filePath?.takeIf { it.isNotBlank() } ?: songUri
    if (status != BatchTaskStatus.SKIPPED) {
        return if (errorMessage.isNullOrBlank()) path else "$path\n$errorMessage"
    }

    // 跳过时 resultJson 存放处理器的原因原文。成功时可能是批量重命名等操作的结果数据。
    val reason = resultJson?.trim()?.takeIf { it.isNotEmpty() } ?: errorMessage?.trim().orEmpty()
    val message = skipReasonRes(reason, operation)?.let { resources.getString(it) } ?: reason
    return "$message\n$path"
}

@StringRes
private fun skipReasonRes(reason: String, operation: LyricsOperation?): Int? = when (reason) {
    "" -> R.string.batch_skip_unrecorded
    "No config" -> R.string.batch_skip_no_config
    "Song not found" -> R.string.batch_skip_song_not_found
    "Same file name" -> R.string.batch_skip_same_name
    "ReplayGain already exists" -> R.string.batch_skip_gain_exists
    "No changes", "No fields to update" -> R.string.batch_skip_no_changes
    "No fields need processing" -> R.string.batch_skip_no_fields
    "No selected metadata source available" -> R.string.batch_skip_no_metadata_source
    "No match found" -> R.string.batch_skip_no_match
    "No match detail found" -> R.string.batch_skip_no_match_detail
    "No lyrics" -> R.string.batch_skip_no_lyrics
    "No cover" -> R.string.batch_skip_no_cover
    "Lyrics already exist" -> R.string.batch_skip_lyrics_exist
    "No matching lyrics file" -> R.string.batch_skip_lyrics_file_missing
    "Multiple matching lyrics files" -> R.string.batch_skip_lyrics_file_ambiguous
    "Lyrics file is empty" -> R.string.batch_skip_lyrics_file_empty
    "Audio file name changed" -> R.string.batch_skip_audio_name_changed
    "Imported lyrics are unchanged" -> R.string.batch_skip_lyrics_unchanged
    "Cover already exists" -> R.string.batch_skip_cover_exists
    "Lyrics matching is disabled" -> R.string.batch_skip_lyrics_disabled
    "Cover matching is disabled" -> R.string.batch_skip_cover_disabled
    "No enabled lyrics source" -> R.string.batch_skip_no_lyrics_source
    "No enabled cover source" -> R.string.batch_skip_no_cover_source
    "No reliable lyrics match" -> R.string.batch_skip_no_lyrics_match
    "No reliable cover match" -> R.string.batch_skip_no_cover_match
    "Lyrics are empty" -> R.string.batch_skip_empty_lyrics
    "Converted lyrics are empty" -> R.string.batch_skip_empty_output
    "Converted lyrics are unchanged" -> when (operation) {
        LyricsOperation.REMOVE_TAGS -> R.string.batch_skip_no_rule_match
        LyricsOperation.REMOVE_EMPTY -> R.string.batch_skip_no_empty_lines
        else -> R.string.batch_skip_lyrics_unchanged
    }
    "Lyrics changed since the task was created" -> R.string.batch_skip_lyrics_changed
    "No column mapping for this song" -> R.string.batch_skip_no_mapping
    "Already target format" -> R.string.batch_skip_same_format
    "No original lyric lines" -> R.string.batch_skip_no_original
    "Unknown lyrics format", "Cannot process lyrics: UNRECOGNIZED_FORMAT" -> R.string.batch_skip_unknown_format
    "Cannot process lyrics: WORD_TIMING_REQUIRED" -> R.string.batch_skip_no_word_timing
    else -> when {
        reason.startsWith("Match score too low:") -> R.string.batch_skip_low_score
        reason.endsWith("source lyrics have no word-level timing") -> R.string.batch_skip_no_word_timing
        else -> null
    }
}
