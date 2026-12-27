package com.lonx.lyrico.ui.screens.edit

import android.os.Bundle
import com.lonx.audiotag.model.AudioTagData

/** 只描述标签读写，输入状态由列表中的字段自己持有。 */
internal class SimpleTextField(
    val valueOf: (AudioTagData) -> String?,
    val write: AudioTagData.(String?) -> AudioTagData,
)

internal val simpleTextFields = mapOf(
    "title" to SimpleTextField(AudioTagData::title) { copy(title = it) },
    "artist" to SimpleTextField(AudioTagData::artist) { copy(artist = it) },
    "album_artist" to SimpleTextField(AudioTagData::albumArtist) { copy(albumArtist = it) },
    "album" to SimpleTextField(AudioTagData::album) { copy(album = it) },
    "date" to SimpleTextField(AudioTagData::date) { copy(date = it) },
    "language" to SimpleTextField(AudioTagData::language) { copy(language = it) },
    "genre" to SimpleTextField(AudioTagData::genre) { copy(genre = it) },
    "composer" to SimpleTextField(AudioTagData::composer) { copy(composer = it) },
    "lyricist" to SimpleTextField(AudioTagData::lyricist) { copy(lyricist = it) },
    "copyright" to SimpleTextField(AudioTagData::copyright) { copy(copyright = it) },
    "comment" to SimpleTextField(AudioTagData::comment) { copy(comment = it) },
    "track_gain" to SimpleTextField(AudioTagData::replayGainTrackGain) { copy(replayGainTrackGain = it) },
    "track_peak" to SimpleTextField(AudioTagData::replayGainTrackPeak) { copy(replayGainTrackPeak = it) },
    "album_gain" to SimpleTextField(AudioTagData::replayGainAlbumGain) { copy(replayGainAlbumGain = it) },
    "album_peak" to SimpleTextField(AudioTagData::replayGainAlbumPeak) { copy(replayGainAlbumPeak = it) },
    "reference_loudness" to SimpleTextField(AudioTagData::replayGainReferenceLoudness) {
        copy(replayGainReferenceLoudness = it)
    },
)

// LazyColumn 只保存屏幕附近的输入框。进程重建时单独恢复改动过的文本，不保存图片字节。
private val draftFields = simpleTextFields + mapOf(
    "lyrics" to SimpleTextField(AudioTagData::lyrics) { copy(lyrics = it) },
    "track_number" to SimpleTextField(AudioTagData::trackNumber) { copy(trackNumber = it) },
    "disc_number" to SimpleTextField({ it.discNumber?.toString() }) { copy(discNumber = it?.toIntOrNull()) },
)

internal fun EditMetadataUiState.saveTextDraft(): Bundle {
    val result = Bundle()
    val original = originalTagData ?: return result
    val edited = editingTagData ?: return result
    for ((code, field) in draftFields) {
        val value = field.valueOf(edited)
        if (value != field.valueOf(original)) result.putString(code, value)
    }
    if (!result.isEmpty) result.putString("uri", songInfo?.uriString)
    return result
}

internal fun Bundle.restoreTextDraft(uri: String, current: AudioTagData): AudioTagData? {
    if (getString("uri") != uri) return null
    var draft = current
    for ((code, field) in draftFields) {
        if (containsKey(code)) draft = field.write(draft, getString(code))
    }
    return draft
}

internal fun editedValue(data: AudioTagData?, field: SimpleTextField): String =
    data?.let(field.valueOf).orEmpty()

/** 比较两个字符串是否相等，将 null 和空字符串视为相等。 */
internal fun String?.isEqualIgnoringBlank(other: String?): Boolean {
    val thisBlank = this.isNullOrBlank()
    val otherBlank = other.isNullOrBlank()
    return if (thisBlank && otherBlank) {
        true
    } else if (!thisBlank && !otherBlank) {
        this == other
    } else {
        false
    }
}
