package com.lonx.lyrico.data.song.tag

import com.lonx.audiotag.model.AudioPicture
import com.lonx.audiotag.model.AudioPictureSupport
import com.lonx.audiotag.model.AudioTagData
import com.lonx.audiotag.model.AudioTagKeys
import com.lonx.audiotag.model.type
import com.lonx.audiotag.rw.AudioTagReader

/** 仅核对本次提交的键。原始属性可以区分真正的标签和来自其他独立字段的展示后备值。 */
internal fun AudioTagMutation.firstMismatch(saved: AudioTagData, pictures: List<AudioPicture>?): String? {
    val raw = saved.rawProperties.orEmpty()
    for ((key, expected) in updates) {
        if (AudioTagKeys.aliasesFor(key).any { alias -> raw[alias]?.any { it.isNotEmpty() } == true }) return key
        val values = raw[key].orEmpty()
        if (expected.isEmpty()) {
            if (values.any { it.isNotEmpty() }) return key
        } else if (values.none { matchesTagValue(key, expected, it) }) {
            return key
        }
    }
    if (rating != null && rating != (saved.rating ?: 0)) return "RATING"
    if (pictures != null && !saved.matchesPictures(pictures)) return "PICTURE"
    return null
}

internal fun matchesTagValue(key: String, expected: String, actual: String): Boolean {
    if (expected == actual) return true
    if (key == "DATE" && expected.getOrNull(10) == 'T' && expected.replaceRange(10, 11, " ") == actual) return true
    if (key == "GENRE") {
        expected.toIntOrNull()?.let { if (it in 0..254 && AudioTagReader.id3GenreName(it) == actual) return true }
    }
    if (key == "TRACKNUMBER" || key == "DISCNUMBER") {
        val number = expected.substringBefore('/').toIntOrNull() ?: return false
        if (actual.substringBefore('/').toIntOrNull() != number) return false
        // 只修改序号时，保留原有总数。
        return '/' !in expected || expected.substringAfter('/').toIntOrNull() == actual.substringAfter('/', "").toIntOrNull()
    }
    return expected.replace("\r\n", "\n").trim() == actual.replace("\r\n", "\n").trim()
}

private fun AudioTagData.matchesPictures(expected: List<AudioPicture>): Boolean {
    if (pictures.size != expected.size) return false
    val remaining = pictures.toMutableList()
    for (wanted in expected) {
        val index = remaining.indexOfFirst { actual ->
            (pictureSupport == AudioPictureSupport.CoverOnly || actual.type == wanted.type) &&
                (pictureSupport != AudioPictureSupport.Typed || actual.description == wanted.description) &&
                actual.data.contentEquals(wanted.data)
        }
        if (index < 0) return false
        remaining.removeAt(index)
    }
    return true
}
