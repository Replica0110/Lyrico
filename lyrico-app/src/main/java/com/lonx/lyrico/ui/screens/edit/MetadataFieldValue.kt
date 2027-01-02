package com.lonx.lyrico.ui.screens.edit

import android.os.Bundle
import com.lonx.audiotag.model.AudioTagData
import com.lonx.audiotag.model.CustomTagField
import com.lonx.lyrico.data.editfield.CustomTagKey
import com.lonx.lyrico.data.editfield.EditFieldRegistry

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

private inline fun forEachTextChange(
    original: AudioTagData,
    edited: AudioTagData,
    onChange: (String, String?) -> Unit,
) {
    for ((code, field) in draftFields) {
        val value = field.valueOf(edited)
        if (!value.isEqualIgnoringBlank(field.valueOf(original))) onChange(code, value)
    }
    if (original.customFields != edited.customFields) {
        val before = original.customFields.associateBy { CustomTagKey.normalize(it.key) }
        val after = edited.customFields.associateBy { CustomTagKey.normalize(it.key) }
        for (key in before.keys + after.keys) {
            if (key == null) continue
            val value = after[key]?.value
            if (!value.isEqualIgnoringBlank(before[key]?.value)) onChange(EditFieldRegistry.customTagCode(key), value)
        }
    }
}

internal fun EditMetadataUiState.hasUnsavedChanges(): Boolean {
    val original = originalTagData ?: return false
    val edited = editingTagData ?: return false
    if (original === edited) return false
    forEachTextChange(original, edited) { _, _ -> return true }
    return (original.rating ?: 0) != (edited.rating ?: 0) ||
        !original.picUrl.isEqualIgnoringBlank(edited.picUrl) ||
        original.pictures != edited.pictures
}

internal fun EditMetadataUiState.saveTextDraft(): Bundle {
    val result = Bundle()
    val original = originalTagData ?: return result
    val edited = editingTagData ?: return result
    forEachTextChange(original, edited, result::putString)
    if (!result.isEmpty) result.putString("uri", songInfo?.uriString)
    return result
}

internal fun Bundle.restoreTextDraft(uri: String, current: AudioTagData): AudioTagData? {
    if (getString("uri") != uri) return null
    var draft = current
    for ((code, field) in draftFields) {
        if (containsKey(code)) draft = field.write(draft, getString(code))
    }
    // 只覆盖改动过的键，其余自定义标签保留刚从文件读取的值和顺序。
    val changes = keySet().mapNotNull(EditFieldRegistry::customTagKeyOf)
    if (changes.isEmpty()) return draft
    val fields = draft.customFields.toMutableList()
    for (key in changes) {
        val value = getString(EditFieldRegistry.customTagCode(key))
        val index = fields.indexOfFirst { CustomTagKey.normalize(it.key) == key }
        when {
            value == null -> fields.removeAll { CustomTagKey.normalize(it.key) == key }
            index >= 0 -> fields[index] = CustomTagField(key, value)
            else -> fields.add(CustomTagField(key, value))
        }
    }
    return draft.copy(customFields = fields)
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
