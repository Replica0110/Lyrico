package com.lonx.lyrico.domain.lyrics.document

import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.defaultLyricsLineOrder
import com.lonx.lyrico.data.lyrics.document.LyricsDocument
import com.lonx.lyrico.data.lyrics.document.LyricsDocumentLine
import com.lonx.lyrico.data.lyrics.document.LyricsTrackType
import com.lonx.lyrico.domain.lyrics.LyricsColumnSorter

/** A local edit must leave LRC tags, offsets, extra columns and untimed text byte-for-byte intact. */
internal fun LyricsDocument.writeAnnotated(raw: String, format: LyricsFormat, original: LyricsDocument): String {
    if (this == original) return raw
    if (format == LyricsFormat.TTML) {
        return TtmlWriter.write(this, defaultLyricsLineOrder, false).ifBlank { raw }
    }
    val generated = tracks.filter { it.type == LyricsTrackType.Romanization }.flatMap { it.lines }
        .filter { EXPLICIT_READING_SPACING in it.extensions.values }
    if (generated.isEmpty()) return raw
    val originals = original.tracks.firstOrNull { it.type == LyricsTrackType.Original }
        ?.lines?.associateBy { it.anchor() } ?: return raw
    val lines = LyricsColumnSorter.analyze(raw).lines
    // Reuse the parser's repeated timestamp and vocal prefix rules, including enhanced LRC.
    val sources = lines.map { PlainLrcParser.parse(it.text).tracks.first().lines }
    val groups = mutableMapOf<Pair<Long?, String?>, MutableList<Int>>()
    sources.forEachIndexed { index, parsed ->
        for (line in parsed) groups.getOrPut(line.anchor()) { mutableListOf() }.add(index)
    }
    val translations = tracks.filter { it.type == LyricsTrackType.Translation }.flatMap { it.lines }.toSet()
    val insertions = mutableMapOf<Int, MutableList<String>>()
    val replacements = mutableMapOf<Int, MutableList<String>>()
    for (reading in generated) {
        val group = groups[reading.anchor()] ?: return raw
        val source = originals[reading.anchor()] ?: return raw
        if (source !in sources[group.first()]) return raw
        val rendered = reading.writeReadingLrc(format)
        if (rendered.isBlank() || '\n' in rendered || '\r' in rendered) return raw
        // Only replace a source row that annotation did not retain as a translation.
        val target = group.drop(1).singleOrNull { row ->
            sources[row].any { it.anchor() == reading.anchor() && it !in translations }
        }
        if (target != null) {
            replacements.getOrPut(target) { mutableListOf() }.add(rendered)
        } else if (group.size >= 3) {
            return raw
        } else {
            insertions.getOrPut(group.first()) { mutableListOf() }.add(rendered)
        }
    }
    // A shared multi-timestamp row may also belong to an unchanged verse. Never erase it.
    if (replacements.any { (index, edits) -> index in insertions || sources[index].size != edits.size }) return raw
    val fallbackEnding = lines.firstOrNull { it.ending.isNotEmpty() }?.ending ?: "\n"
    return buildString {
        if (raw.startsWith('\uFEFF')) append('\uFEFF')
        lines.forEachIndexed { index, line ->
            val ending = line.ending.ifEmpty { fallbackEnding }
            append(replacements[index]?.joinToString(ending) ?: line.text)
            insertions[index]?.forEach { append(ending).append(it) }
            append(line.ending)
        }
    }
}

private fun LyricsDocumentLine.anchor() = startMs to agentId
