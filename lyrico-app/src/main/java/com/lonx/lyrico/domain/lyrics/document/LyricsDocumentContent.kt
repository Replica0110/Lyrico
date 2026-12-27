package com.lonx.lyrico.domain.lyrics.document

import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.document.LyricsDocument
import com.lonx.lyrico.data.lyrics.document.LyricsDocumentLine
import com.lonx.lyrico.data.lyrics.document.LyricsTrackType
import com.lonx.lyrico.domain.lyrics.LyricsTimestamp

internal fun LyricsDocumentLine.ttmlEndMs(): Long {
    endMs?.let { return it }
    val last = words.lastOrNull { it.startMs != null }
    return last?.endMs ?: LyricsTimestamp.shift(last?.startMs ?: startMs ?: 0L, 2_000L)
}

internal fun LyricsDocument.hasUntimedOriginalText(): Boolean =
    tracks.firstOrNull { it.type == LyricsTrackType.Original }?.lines.orEmpty()
        .any { it.startMs == null && it.visibleText().isNotBlank() }

internal fun LyricsDocument.hasRenderableLyrics(format: LyricsFormat): Boolean {
    if (format == LyricsFormat.TTML) return hasTtmlLyrics()
    val originals = tracks.firstOrNull { it.type == LyricsTrackType.Original }?.lines.orEmpty()
    if (originals.any { it.startMs != null && it.visibleText().isNotBlank() }) return true

    return originals.indices.any { index ->
        listOf(LyricsTrackType.Translation, LyricsTrackType.Romanization).any { type ->
            linkedLinesForOriginal(index, type).any { it.visibleText().isNotBlank() }
        }
    }
}

/** Content counts only when the writer can attach it to an original line with a start time. */
internal fun LyricsDocument.hasTtmlLyrics(): Boolean {
    val originals = tracks.firstOrNull { it.type == LyricsTrackType.Original }?.lines.orEmpty()
    val writable = originals.withIndex().filter { it.value.startMs != null }
    if (writable.any { it.value.visibleText().isNotBlank() }) return true

    return writable.any { (index, _) ->
        linkedLinesForOriginal(index).any { it.visibleText().isNotBlank() }
    }
}

/** Uses the same sidecar, inline-translation and background associations as the TTML writer. */
internal fun LyricsDocument.linkedLinesForOriginal(
    originalIndex: Int,
    type: LyricsTrackType? = null
): List<LyricsDocumentLine> {
    val originals = tracks.firstOrNull { it.type == LyricsTrackType.Original }?.lines.orEmpty()
    val original = originals.getOrNull(originalIndex) ?: return emptyList()
    if (original.startMs == null) return emptyList()
    val background = tracks.firstOrNull { it.type == LyricsTrackType.Background }?.lines.orEmpty()
    val translations = tracks.filter { it.type == LyricsTrackType.Translation }
    val romanizations = tracks.filter { it.type == LyricsTrackType.Romanization }

    return buildList {
        if (type == null || type == LyricsTrackType.Background) {
            val byKey = original.linkKey?.let { key -> background.filter { it.linkKey == key } }
                ?.takeIf { it.isNotEmpty() }
            addAll(byKey ?: background.filter { it.linkKey == null && it.startMs == original.startMs })
        }
        if (type == null || type == LyricsTrackType.Translation) {
            translations.forEach { track ->
                addAll(track.lines.filter { it.linkedOriginalIndex(originals) == originalIndex })
            }
        }
        if (type == null || type == LyricsTrackType.Romanization) {
            romanizations.forEach { track ->
                addAll(track.lines.filter { it.linkedOriginalIndex(originals) == originalIndex })
            }
        }
    }
}

/** 同一原文可对应多个语言版本，按源文件顺序保留每一行及其词时间。 */
internal fun LyricsDocument.linkedLinesByOriginal(
    originals: List<LyricsDocumentLine>,
    type: LyricsTrackType,
    removeEmptyLines: Boolean,
): Map<Int, List<LyricsDocumentLine>> = buildMap<Int, MutableList<LyricsDocumentLine>> {
    for (track in tracks) {
        if (track.type != type) continue
        for (line in track.lines) {
            if (removeEmptyLines && line.isBlankOrPlaceholder()) continue
            val index = line.linkedOriginalIndex(originals) ?: continue
            getOrPut(index) { mutableListOf() }.add(line)
        }
    }
}

internal fun LyricsDocumentLine.linkedOriginalIndex(originals: List<LyricsDocumentLine>): Int? {
    linkKey?.let { key ->
        return originals.indexOfFirst { it.linkKey == key }.takeIf { it >= 0 }
    }
    startMs?.let { start ->
        // 同戳既有指定声部又有未标声部时，未标记的副轨优先跟随未标记的原文。
        var fallback: Int? = null
        originals.forEachIndexed { index, original ->
            if (original.startMs != start) return@forEachIndexed
            if (original.agentId == agentId) return index
            if (agentId == null && fallback == null) fallback = index
        }
        return fallback
    }
    return null
}

internal fun LyricsDocumentLine.needsRomanizationSeparator(previous: String, current: String): Boolean {
    if (EXPLICIT_READING_SPACING in extensions.values) return false
    return previous.lastOrNull()?.isWhitespace() != true && current.firstOrNull()?.isWhitespace() != true
}
