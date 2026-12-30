package com.lonx.lyrico.domain.lyrics

import com.lonx.lyrico.data.lyrics.document.LyricsAgentType
import com.lonx.lyrico.data.lyrics.document.LyricsDocument
import com.lonx.lyrico.data.lyrics.document.LyricsDocumentLine
import com.lonx.lyrico.data.lyrics.document.LyricsTrackType
import com.lonx.lyrico.domain.lyrics.document.isBlankOrPlaceholder
import com.lonx.lyrico.domain.lyrics.document.linkedLinesByOriginal
import com.lonx.lyrico.domain.lyrics.document.sourceTimestampOffsetMs
import com.lonx.lyrico.domain.lyrics.document.timedRubyBases
import com.lonx.lyrico.domain.lyrics.document.visibleText
import com.lonx.lyrico.domain.lyrics.document.withRomanizationSpacing
import java.util.TreeSet

/** 缺少结束戳和后续时间戳时，用于估算末词的扫色时长。 */
private const val LAST_LINE_DURATION_MS = 5_000L

internal data class LyricsPreviewWord(
    val startMs: Long,
    val endMs: Long,
    // UTF-16 区间 [startOffset, endOffset)，与 Compose 文本布局使用同一套索引。
    val startOffset: Int,
    val endOffset: Int,
)

internal data class LyricsPreviewRuby(
    val startOffset: Int,
    val endOffset: Int,
    val text: String,
    val startMs: Long?,
    val endMs: Long?,
    // 注音音节的文字区间相对本条注音，外层区间则指向原文。
    val words: List<LyricsPreviewWord> = emptyList(),
)

internal enum class LyricsPreviewVoice { Lead, Second, Group }

/** 同一行可有多条副轨，每条的逐字区间都相对自己的显示文本。 */
internal data class LyricsPreviewDetail(
    val type: LyricsTrackType,
    val text: String,
    val words: List<LyricsPreviewWord>,
    val startMs: Long? = words.firstOrNull()?.startMs,
    val endMs: Long? = words.lastOrNull()?.endMs,
) {
    fun isVisible(showRomanization: Boolean, showTranslation: Boolean): Boolean = when (type) {
        LyricsTrackType.Romanization -> showRomanization
        LyricsTrackType.Translation -> showTranslation
        else -> true
    }
}

internal data class LyricsPreviewLine(
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val words: List<LyricsPreviewWord>,
    val details: List<LyricsPreviewDetail> = emptyList(),
    val ruby: List<LyricsPreviewRuby> = emptyList(),
    val agentId: String? = null,
    val voice: LyricsPreviewVoice = LyricsPreviewVoice.Lead,
    val isBackground: Boolean = false,
)

internal class LyricsPreviewTimeline private constructor(
    private val sourceLines: List<LyricsPreviewLine>,
    private val untimedText: String = "",
    // 文件时间戳 0 在播放时钟上的位置，包含 LRC 自带的 offset 标签。
    val timestampOriginMs: Long = 0L,
) {
    // 没有时间戳的 TTML 仍保留演唱者、注音与副轨，纯文本继续沿用原始换行。
    val lines = sourceLines.filter { it.endMs > it.startMs }.sortedBy { it.startMs }.ifEmpty { sourceLines }
    val hasLyrics = sourceLines.isNotEmpty() || untimedText.isNotBlank()
    val hasTiming = lines.any { it.endMs > it.startMs }
    val hasRuby = lines.any { it.ruby.isNotEmpty() }
    val hasRomanization = lines.any { line -> line.details.any { it.type == LyricsTrackType.Romanization } }
    val hasTranslation = lines.any { line -> line.details.any { it.type == LyricsTrackType.Translation } }
    val isDuet = lines.any { !it.isBackground && it.voice == LyricsPreviewVoice.Second } &&
        lines.any { !it.isBackground && it.voice == LyricsPreviewVoice.Lead }

    // 同时开始的行共用下一组的边界，末组没有后续起点。滚动和高亮使用同一份分组。
    private val nextGroupIndices = IntArray(lines.size).also { indices ->
        var first = 0
        while (first < lines.size) {
            var next = first + 1
            while (next < lines.size && lines[next].startMs == lines[first].startMs) next++
            indices.fill(next, first, next)
            first = next
        }
    }

    fun nextGroupIndex(index: Int): Int = nextGroupIndices[index]

    // 同一句共用原文的结束边界。提前量只占用句间停顿，末句没有下一次切换。
    fun highlightEndMs(index: Int, fadeLeadMs: Long = 0L): Long {
        val next = lines.getOrNull(nextGroupIndex(index)) ?: return Long.MAX_VALUE
        return maxOf(lines[index].endMs, next.startMs - fadeLeadMs)
    }

    fun isTrackActive(index: Int, positionMs: Long, detail: LyricsPreviewDetail? = null): Boolean {
        if (!hasTiming) return false
        val start = detail?.startMs ?: lines[index].startMs
        return positionMs >= start && positionMs < highlightEndMs(index)
    }

    fun isRowActive(index: Int, positionMs: Long, showRomanization: Boolean, showTranslation: Boolean): Boolean =
        isTrackActive(index, positionMs) || lines[index].details.any {
            it.startMs != null && it.isVisible(showRomanization, showTranslation) && isTrackActive(index, positionMs, it)
        }

    /** 前奏返回 -1，间奏保持上一行的滚动位置。 */
    fun lineIndex(positionMs: Long): Int {
        if (!hasTiming) return -1
        var low = 0
        var high = lines.size
        while (low < high) {
            val middle = (low + high) ushr 1
            if (lines[middle].startMs <= positionMs) low = middle + 1 else high = middle
        }
        var anchor = low - 1
        // 同时开始的声部靠在一起，第一行作为滚动锚点。
        while (anchor > 0 && lines[anchor - 1].startMs == lines[anchor].startMs) anchor--
        return anchor
    }

    fun plainText(showRomanization: Boolean, showTranslation: Boolean): String {
        if (sourceLines.isEmpty()) return untimedText
        // 纯文本沿用原文及副轨的复制顺序，和声仅在没有正文时作为可读内容。
        val hasMain = sourceLines.any { !it.isBackground }
        return buildString {
            for (line in sourceLines) {
                if (hasMain && line.isBackground) continue
                if (line.text.isNotEmpty()) appendLine(line.text)
                for (detail in line.details) {
                    if (detail.isVisible(showRomanization, showTranslation)) appendLine(detail.text)
                }
            }
        }.trim()
    }

    companion object {
        fun parse(raw: String): LyricsPreviewTimeline {
            val document = LyricsParser.parseDocumentOrNull(raw, preserveTiming = true)
            if (document != null) return LyricsPreviewTimeline(
                document.previewLines(), timestampOriginMs = document.sourceTimestampOffsetMs,
            )
            // 未识别的纯文本可以直接阅读。不要把损坏的 TTML 或 LRC 标记当成歌词输出。
            val text = if (LyricsParser.detectFormat(raw) == null) raw.trim() else ""
            return LyricsPreviewTimeline(emptyList(), text)
        }
    }
}

private fun LyricsDocument.previewLines(): List<LyricsPreviewLine> {
    val originals = tracks.firstOrNull { it.type == LyricsTrackType.Original }?.lines ?: return emptyList()
    val background = tracks.filter { it.type == LyricsTrackType.Background }.flatMap { it.lines }
    val voices = previewVoices(originals, background)
    val translations = linkedLinesByOriginal(originals, LyricsTrackType.Translation, removeEmptyLines = true)
    val romanizations = linkedLinesByOriginal(originals, LyricsTrackType.Romanization, removeEmptyLines = true)
    val starts = originals.mapNotNullTo(TreeSet()) { it.startMs }
    // 先用原始时间匹配各轨，再应用 LRC 的正值提前、负值延后，避免靠近零点的行被合并。
    val offset = sourceTimestampOffsetMs
    fun LyricsDocumentLine.detail(type: LyricsTrackType, originalStart: Long?, originalEnd: Long?): LyricsPreviewDetail {
        val text = visibleText()
        val last = words.lastOrNull { it.startMs != null }
        val start = last?.startMs ?: startMs ?: originalStart ?: return LyricsPreviewDetail(type, text, emptyList())
        // 同戳且没有独立结束时间的副轨随整组显示，不为整行文字伪造逐字时标。
        if (last == null && start == originalStart && endMs == null) {
            return LyricsPreviewDetail(type, text, emptyList())
        }
        // 副轨的末词可以晚于原文结束。只有缺少结束戳时才参考原文或后续行。
        val end = last?.endMs?.takeIf { it > start } ?: endMs?.takeIf { it > start }
            ?: originalEnd?.takeIf { it > start } ?: starts.higher(start)
            ?: LyricsTimestamp.shift(start, LAST_LINE_DURATION_MS)
        if (last == null) {
            return LyricsPreviewDetail(type, text, emptyList(), playbackTime(start, offset), playbackTime(end, offset))
        }
        return LyricsPreviewDetail(type, text, previewWords(text.length, end, offset))
    }

    fun preview(original: LyricsDocumentLine, index: Int?): LyricsPreviewLine? {
        // 仅将字形和音节可一一对应的多字注音拆开，合读词保持完整。
        val line = if (original.words.any { it.ruby.size > 1 }) {
            original.copy(words = original.words.flatMap { it.timedRubyBases() })
        } else original
        val text = if (line.isBlankOrPlaceholder()) "" else line.visibleText()
        // 只有文本的 TTML 段落不参与定位，仍可显示、复制和切换副轨。
        val start = line.startMs
        val lastWord = line.words.lastOrNull { it.startMs != null }
        // 另一位演唱者可以在本行的末词之前开唱。没有结束戳时从末词起寻找下一处边界。
        val end = if (start == null) null else {
            val lastStart = maxOf(start, lastWord?.startMs ?: start)
            (line.endMs ?: lastWord?.endMs)?.takeIf { it > start }
                ?: starts.higher(lastStart) ?: LyricsTimestamp.shift(lastStart, LAST_LINE_DURATION_MS)
        }
        val details: List<LyricsPreviewDetail> = if (index == null) emptyList() else buildList {
            romanizations[index]?.forEach {
                add(it.withRomanizationSpacing().detail(LyricsTrackType.Romanization, start, end))
            }
            translations[index]?.forEach { add(it.detail(LyricsTrackType.Translation, start, end)) }
        }
        if (text.isEmpty() && details.isEmpty()) return null
        val id = line.previewAgentId
        // 部分 TTML 只给副轨标了时间。可据此定位整行，原文仍按静态文本处理。
        val rowStart = start?.let { playbackTime(it, offset) }
            ?: details.mapNotNull { it.startMs }.minOrNull()
        val rowEnd = end?.let { playbackTime(it, offset) }
            ?: details.mapNotNull { it.endMs }.maxOrNull()
        return LyricsPreviewLine(
            startMs = rowStart ?: 0L,
            endMs = rowEnd ?: 0L,
            text = text,
            words = if (text.isEmpty() || end == null) emptyList() else line.previewWords(text.length, end, offset),
            details = details,
            ruby = if (text.isEmpty()) emptyList() else line.previewRuby(offset),
            agentId = id,
            voice = id?.let(voices::get) ?: LyricsPreviewVoice.Lead,
            isBackground = index == null,
        )
    }
    return buildList {
        originals.forEachIndexed { index, line -> preview(line, index)?.let(::add) }
        background.forEach { line -> preview(line, null)?.let(::add) }
    }
}

private val LyricsDocumentLine.previewAgentId: String?
    get() = agentId?.trim()?.removePrefix("#")?.takeIf { it.isNotBlank() }

/** 固定 v1/v2 的声部。自定义 ID 按 TTML 声明顺序分配，未声明的按首次出现顺序补齐。 */
private fun LyricsDocument.previewVoices(
    originals: List<LyricsDocumentLine>,
    background: List<LyricsDocumentLine>,
): Map<String, LyricsPreviewVoice> {
    val types = agents.associate { it.id to it.type }
    val singers = originals.mapNotNullTo(linkedSetOf()) { it.previewAgentId }
    val ids = linkedSetOf("v1", "v2")
    ids.addAll(types.keys)
    ids.retainAll(singers)
    ids.addAll(singers)
    // 仅出现在和声的演唱者不占用主唱的位置。
    background.mapNotNullTo(ids) { it.previewAgentId }
    return buildMap {
        var next = LyricsPreviewVoice.Lead
        for (id in ids) {
            val type = types[id]
            val group = type == LyricsAgentType.Group || id.any(Char::isWhitespace) ||
                (id == "v1000" && (type == null || type == LyricsAgentType.Unknown))
            if (group) {
                put(id, LyricsPreviewVoice.Group)
                continue
            }
            val voice = when (id) {
                "v1" -> LyricsPreviewVoice.Lead
                "v2" -> LyricsPreviewVoice.Second
                else -> next
            }
            put(id, voice)
            next = if (voice == LyricsPreviewVoice.Lead) LyricsPreviewVoice.Second else LyricsPreviewVoice.Lead
        }
    }
}

private fun LyricsDocumentLine.previewRuby(offset: Long): List<LyricsPreviewRuby> {
    if (words.none { it.ruby.isNotEmpty() }) return emptyList()
    return buildList {
        var cursor = 0
        for (word in words) {
            val base = cursor
            cursor += word.text.length
            if (word.ruby.isEmpty() || word.text.isBlank()) continue
            val reading = StringBuilder()
            val syllables = buildList {
                for (syllable in word.ruby) {
                    val from = reading.length
                    reading.append(syllable.text)
                    val start = syllable.startMs ?: continue
                    val end = syllable.endMs ?: continue
                    if (end > start && reading.length > from) {
                        add(LyricsPreviewWord(playbackTime(start, offset), playbackTime(end, offset), from, reading.length))
                    }
                }
            }
            if (reading.isBlank()) continue
            // 原文的空格和未定时标点不能参与注音居中，也不能改变后续词的 UTF-16 索引。
            add(LyricsPreviewRuby(
                startOffset = base + word.text.indexOfFirst { !it.isWhitespace() },
                endOffset = base + word.text.indexOfLast { !it.isWhitespace() } + 1,
                text = reading.toString(),
                startMs = word.startMs?.let { playbackTime(it, offset) },
                endMs = word.endMs?.let { playbackTime(it, offset) },
                words = syllables,
            ))
        }
    }
}

// 提前到音频零点之前的词在开播时已经唱过，不能截断到零再与后一词一起扫亮。
private fun playbackTime(time: Long, offset: Long): Long =
    if (offset < 0L) time + offset else LyricsTimestamp.shift(time, offset)

private fun LyricsDocumentLine.previewWords(
    textLength: Int,
    lineEnd: Long,
    offset: Long,
): List<LyricsPreviewWord> {
    if (words.isEmpty()) return emptyList()
    // 倒序可直接取得下一词的边界。未标时间的空格和标点归于前一词，前缀归于首词。
    var nextStart = lineEnd
    var startOffset = textLength
    var endOffset = textLength
    val result = ArrayList<LyricsPreviewWord>(words.size)
    for (word in words.asReversed()) {
        startOffset -= word.text.length
        val start = word.startMs ?: continue
        val end = word.endMs?.takeIf { it > start && it <= nextStart } ?: nextStart
        val shiftedStart = playbackTime(start, offset)
        val shiftedEnd = playbackTime(end, offset)
        if (shiftedEnd <= shiftedStart || endOffset <= startOffset) continue
        result.add(LyricsPreviewWord(shiftedStart, shiftedEnd, startOffset, endOffset))
        nextStart = start
        endOffset = startOffset
    }
    if (result.isNotEmpty() && endOffset > 0) {
        result[result.lastIndex] = result.last().copy(startOffset = 0)
    }
    return result.asReversed()
}
