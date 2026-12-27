package com.lonx.lyrico.domain.lyrics.document

import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.LyricsLineTrack
import com.lonx.lyrico.data.lyrics.document.LyricsAgent
import com.lonx.lyrico.data.lyrics.document.LyricsDocument
import com.lonx.lyrico.data.lyrics.document.LyricsDocumentLine
import com.lonx.lyrico.data.lyrics.document.LyricsDocumentWord
import com.lonx.lyrico.data.lyrics.document.LyricsMetadata
import com.lonx.lyrico.data.lyrics.document.LyricsTrack
import com.lonx.lyrico.data.lyrics.document.LyricsTrackType
import com.lonx.lyrico.data.lyrics.normalizedLyricsLineOrder
import com.lonx.lyrico.domain.lyrics.LyricsTimestamp


private val VOCAL_AGENT = Regex("v\\d+")
private val VOCAL_PREFIX = Regex("""[\s\uFEFF]*(v\d+)\s*[:：]\s*""")

/** 演唱标记仅可出现在开头的时间戳之间或之后，正文开始后遇到的 v1: 保持原样。 */
private fun String.vocalPrefix(): MatchResult? {
    if ('v' !in this) return null
    var offset = 0
    while (true) {
        val prefix = VOCAL_PREFIX.matchAt(this, offset)
        if (prefix != null) {
            // v1:[时间] 也可识别，普通未定时的 v1: 文本不在这里消费。
            return prefix.takeIf {
                offset > 0 || LyricsTimestamp.lrcTimePattern.matchAt(this, it.range.last + 1) != null
            }
        }
        while (offset < length && (this[offset].isWhitespace() || this[offset] == '\uFEFF')) offset++
        val timestamp = LyricsTimestamp.lrcTimePattern.matchAt(this, offset) ?: return null
        offset = timestamp.range.last + 1
    }
}

object PlainLrcParser : LyricsFormatParser {
    override val format: LyricsFormat = LyricsFormat.PLAIN_LRC

    override fun parse(raw: String, preserveTiming: Boolean): LyricsDocument = parseLrc(raw, format, preserveTiming)
}

object VerbatimLrcParser : LyricsFormatParser {
    override val format: LyricsFormat = LyricsFormat.VERBATIM_LRC

    override fun parse(raw: String, preserveTiming: Boolean): LyricsDocument = parseLrc(raw, format, preserveTiming)
}

object EnhancedLrcParser : LyricsFormatParser {
    override val format: LyricsFormat = LyricsFormat.ENHANCED_LRC

    override fun parse(raw: String, preserveTiming: Boolean): LyricsDocument = parseLrc(raw, format, preserveTiming)
}

object PlainLrcWriter : LyricsFormatWriter {
    override val format: LyricsFormat = LyricsFormat.PLAIN_LRC
    override fun write(document: LyricsDocument, lineOrder: List<LyricsLineTrack>, removeEmptyLines: Boolean): String =
        writeLrc(document, lineOrder, removeEmptyLines, LyricsFormat.PLAIN_LRC)
}

object EnhancedLrcWriter : LyricsFormatWriter {
    override val format: LyricsFormat = LyricsFormat.ENHANCED_LRC
    override fun write(document: LyricsDocument, lineOrder: List<LyricsLineTrack>, removeEmptyLines: Boolean): String =
        writeLrc(document, lineOrder, removeEmptyLines, LyricsFormat.ENHANCED_LRC)
}

object VerbatimLrcWriter : LyricsFormatWriter {
    override val format: LyricsFormat = LyricsFormat.VERBATIM_LRC
    override fun write(document: LyricsDocument, lineOrder: List<LyricsLineTrack>, removeEmptyLines: Boolean): String {
        return writeLrc(document, lineOrder, removeEmptyLines, LyricsFormat.VERBATIM_LRC)
    }
}

private fun writeLrc(
    document: LyricsDocument,
    lineOrder: List<LyricsLineTrack>,
    removeEmptyLines: Boolean,
    format: LyricsFormat
): String {
    val builder = StringBuilder()
    val agentIds = (document.agents.map { it.id } + document.tracks.flatMap { track ->
        track.lines.mapNotNull { it.agentId }
    }).distinct()
    val usedAgents = agentIds.filter { VOCAL_AGENT.matches(it) }.toMutableSet()
    var nextAgent = 1
    val vocalAgents = agentIds.associateWith { id ->
        if (VOCAL_AGENT.matches(id)) id else {
            while ("v$nextAgent" in usedAgents) nextAgent++
            "v${nextAgent++}".also { usedAgents.add(it) }
        }
    }
    document.forEachOrderedLine(lineOrder, removeEmptyLines) { track, line, fallback ->
        val timedLine = if (line.startMs == null) line.copy(startMs = fallback) else line
        val outputLine = if (track == LyricsLineTrack.ROMANIZATION) timedLine.withRomanizationSpacing() else timedLine
        when {
            format == LyricsFormat.PLAIN_LRC -> appendLine(builder, outputLine)
            else -> appendTimedLine(builder, outputLine, format,
                if (format == LyricsFormat.ENHANCED_LRC) outputLine.agentId?.let(vocalAgents::get) else null)
        }
    }
    return builder.toString().trim()
}

internal fun LyricsDocument.writePlainText(lineOrder: List<LyricsLineTrack>, removeEmptyLines: Boolean): String {
    val builder = StringBuilder()
    forEachOrderedLine(lineOrder, removeEmptyLines) { track, line, _ ->
        val text = if (track == LyricsLineTrack.ROMANIZATION) line.withRomanizationSpacing().visibleText() else line.visibleText()
        if (text.isNotBlank()) builder.append(text).append("\n")
    }
    return builder.toString().trim()
}

/** 补出的分隔符随前词一起输出，保证预览的字符区间与复制、写出一致。 */
internal fun LyricsDocumentLine.withRomanizationSpacing(): LyricsDocumentLine {
    if (words.size < 2) return this
    return copy(words = words.mapIndexed { index, word ->
        val next = words.getOrNull(index + 1)
        if (word.startMs != null && next?.startMs != null && needsRomanizationSeparator(word.text, next.text)) {
            word.copy(text = word.text + " ")
        } else word
    })
}

/** 保留原始时间边界时，空时间戳标记间奏，未指定的结束时间留给调用方推断。 */
private fun parseLrc(raw: String, sourceFormat: LyricsFormat, preserveTiming: Boolean): LyricsDocument {
    val metadata = mutableMapOf<String, String>()
    val lines = mutableListOf<LyricsDocumentLine>()
    val markers = mutableListOf<LyricsDocumentLine>()
    var hasRepeatedLines = false

    raw.lines().forEach { line ->
        if (line.isBlank()) return@forEach
        val tag = Regex("""^\[([A-Za-z][A-Za-z0-9_-]*):(.*)]$""").matchEntire(line)
        if (tag != null) {
            metadata[tag.groupValues[1]] = tag.groupValues[2].trim()
            return@forEach
        }

        val vocalPrefix = line.vocalPrefix()
        val agentId = vocalPrefix?.groupValues?.get(1)
        val content = if (vocalPrefix != null) line.removeRange(vocalPrefix.range) else line
        val matches = LyricsTimestamp.lrcTimePattern.findAll(content).toList()
        if (matches.isEmpty()) return@forEach
        val repeated = LyricsTimestamp.isRepeatedLine(content, matches)
        if (preserveTiming && (matches.size == 1 || repeated) &&
            content.substring(matches.last().range.last + 1).isBlank()) {
            matches.forEach { markers.add(LyricsDocumentLine(startMs = parseLrcTimeMs(it))) }
            return@forEach
        }
        if (repeated) {
            // One text with several timestamps stands for one line at each of these times.
            hasRepeatedLines = true
            val text = content.substring(matches.last().range.last + 1)
            if (text.isNotEmpty()) matches.map(::parseLrcTimeMs).distinct().forEach { repeatedStart ->
                lines.add(LyricsDocumentLine(startMs = repeatedStart, endMs = if (preserveTiming) null else repeatedStart + 500,
                    text = text, agentId = agentId))
            }
            return@forEach
        }
        val start = parseLrcTimeMs(matches.first())
        val words = mutableListOf<LyricsDocumentWord>()

        matches.forEachIndexed { index, match ->
            val nextStart = matches.getOrNull(index + 1)?.range?.first ?: content.length
            val text = content.substring(match.range.last + 1, nextStart)
            val isLeadingEnhancedLineTimestamp =
                index == 0 &&
                        match.value.startsWith("[") &&
                        matches.getOrNull(index + 1)?.value?.startsWith("<") == true &&
                        text.isBlank()

            if (isLeadingEnhancedLineTimestamp) return@forEachIndexed
            if (text.isEmpty()) return@forEachIndexed

            val wordStart = parseLrcTimeMs(match)
            val wordEnd = matches.getOrNull(index + 1)?.let(::parseLrcTimeMs)
                ?: if (preserveTiming) null else wordStart + 500
            words.add(
                LyricsDocumentWord(
                    startMs = wordStart,
                    endMs = wordEnd,
                    text = text
                )
            )
        }

        if (words.isNotEmpty()) {
            lines.add(
                LyricsDocumentLine(
                    startMs = start,
                    endMs = words.last().endMs,
                    text = words.joinToString("") { it.text },
                    words = if (matches.size > 1) words else emptyList(),
                    agentId = agentId
                )
            )
        }
    }

    // The later repeats belong further down, so restore the time order.
    if (hasRepeatedLines) lines.sortBy { it.startMs }
    // 空时间戳不参与同时间原文、音译与译文的角色判定。
    val tracks = separateLrcTracks(lines).map { track ->
        if (track.type == LyricsTrackType.Original && markers.isNotEmpty()) {
            track.copy(lines = track.lines + markers)
        } else track
    }
    return LyricsDocument(
        metadata = metadata.toLyricsMetadata(),
        agents = lines.mapNotNull { it.agentId }.distinct().map { LyricsAgent(id = it) },
        tracks = tracks,
        sourceFormat = sourceFormat
    )
}

private fun separateLrcTracks(
    lines: List<LyricsDocumentLine>
): List<LyricsTrack> {
    val grouped = lines.sortedBy { it.startMs }.groupBy { it.startMs to it.agentId }
    if (grouped.values.none { it.size > 1 }) {
        return listOf(LyricsTrack(type = LyricsTrackType.Original, lines = lines))
    }

    val original = mutableListOf<LyricsDocumentLine>()
    val translation = mutableListOf<LyricsDocumentLine>()
    val romanization = mutableListOf<LyricsDocumentLine>()
    grouped.values.forEach { group ->
        // LRC has no track roles. Keep the existing positional convention:
        // two lines mean original / translation, three mean original / romanization / translation.
        // Timing granularity cannot identify a track's role.
        original.add(group[0])
        val subLines = group.drop(1)
        if (subLines.size >= 2) {
            romanization.add(subLines[0])
            translation.addAll(subLines.drop(1))
        } else if (subLines.size == 1) {
            translation.add(subLines[0])
        }
    }

    return buildList {
        add(LyricsTrack(type = LyricsTrackType.Original, lines = original))
        if (translation.isNotEmpty()) add(LyricsTrack(type = LyricsTrackType.Translation, lines = translation))
        if (romanization.isNotEmpty()) add(LyricsTrack(type = LyricsTrackType.Romanization, lines = romanization))
    }
}

private fun LyricsDocument.forEachOrderedLine(
    lineOrder: List<LyricsLineTrack>,
    removeEmptyLines: Boolean,
    render: (LyricsLineTrack, LyricsDocumentLine, Long?) -> Unit
) {
    val originals = tracks.firstOrNull { it.type == LyricsTrackType.Original }?.lines.orEmpty()
    val romanizations = linkedLinesByOriginal(originals, LyricsTrackType.Romanization, removeEmptyLines)
    val translations = linkedLinesByOriginal(originals, LyricsTrackType.Translation, removeEmptyLines)
    val order = lineOrder.normalizedLyricsLineOrder()
    val groups = originals.withIndex().groupBy { (_, line) -> Triple(line.startMs, line.agentId, line.linkKey) }
    for (group in groups.values) {
        val (index, original) = group.first()
        for (track in order) {
            val details = when (track) {
                LyricsLineTrack.ORIGINAL -> {
                    for ((_, line) in group) {
                        if (!removeEmptyLines || !line.isBlankOrPlaceholder()) render(track, line, line.startMs)
                    }
                    continue
                }
                LyricsLineTrack.ROMANIZATION -> romanizations[index]
                LyricsLineTrack.TRANSLATION -> translations[index]
            }
            for (line in details.orEmpty()) {
                val linked = if (line.agentId == null && original.agentId != null) {
                    line.copy(agentId = original.agentId)
                } else line
                render(track, linked, original.startMs)
            }
        }
    }
}

internal fun LyricsDocumentLine.writeReadingLrc(format: LyricsFormat): String {
    val output = StringBuilder()
    val reading = if (format == LyricsFormat.PLAIN_LRC) copy(words = emptyList()) else this
    appendTimedLine(output, reading, format, agentId)
    return output.toString().trimEnd('\n')
}

private fun appendTimedLine(
    builder: StringBuilder,
    line: LyricsDocumentLine,
    format: LyricsFormat,
    vocalAgent: String? = null
) {
    val start = line.startMs ?: return
    if (line.words.isEmpty()) {
        if (vocalAgent != null) {
            builder.append("[").append(LyricsTimestamp.formatLrc(start)).append("]")
                .append(vocalAgent).append(":").append(line.visibleText()).append("\n")
        } else appendLine(builder, line)
        return
    }

    val enhanced = format == LyricsFormat.ENHANCED_LRC
    val open = if (enhanced) "<" else "["
    val close = if (enhanced) ">" else "]"
    if (enhanced || vocalAgent != null || line.words.first().startMs != start) {
        builder.append("[").append(LyricsTimestamp.formatLrc(start)).append("]")
    }
    vocalAgent?.let { builder.append(it).append(":") }
    line.words.forEachIndexed { index, word ->
        val wordStart = word.startMs
        if (wordStart != null) {
            builder.append(open)
                .append(LyricsTimestamp.formatLrc(wordStart))
                .append(close)
        }
        builder.append(word.text)
        val next = line.words.getOrNull(index + 1)
        if (next != null && word.endMs != null && word.endMs != next.startMs) {
            builder.append(open).append(LyricsTimestamp.formatLrc(word.endMs)).append(close)
        }
    }
    val lineEnd = line.words.lastOrNull { it.startMs != null }?.endMs ?: line.endMs
    if (lineEnd != null) {
        builder.append(open)
            .append(LyricsTimestamp.formatLrc(lineEnd))
            .append(close)
    }
    builder.append("\n")
}

private fun appendLine(builder: StringBuilder, line: LyricsDocumentLine) {
    val start = line.startMs ?: return
    builder.append("[")
        .append(LyricsTimestamp.formatLrc(start))
        .append("]")
        .append(line.visibleText())
        .append("\n")
}

internal fun LyricsDocumentLine.visibleText(): String {
    return if (words.isNotEmpty()) words.joinToString("") { it.text } else text
}

private fun Map<String, String>.toLyricsMetadata(): LyricsMetadata {
    return LyricsMetadata(
        title = this["ti"],
        artist = this["ar"],
        album = this["al"],
        offsetMs = this["offset"]?.toLongOrNull(),
        extra = filterKeys { it !in setOf("ti", "ar", "al", "offset") }
    )
}

private fun parseLrcTimeMs(match: MatchResult): Long {
    val min = match.groupValues[2].toLong()
    val sec = match.groupValues[3].toLong()
    val ms = match.groupValues[4].padEnd(3, '0').take(3).toLong()
    return (min * 60 + sec) * 1000 + ms
}
