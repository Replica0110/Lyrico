package com.lonx.lyrico.ui.screens.playback.lyrics

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.domain.lyrics.LyricsPreviewRuby
import com.lonx.lyrico.domain.lyrics.LyricsPreviewWord

internal class LyricReadings(
    private val rubies: List<LyricsPreviewRuby>,
    private val timedBase: Boolean,
    private val measurer: TextMeasurer,
    density: Density,
    style: TextStyle,
    font: TextUnit,
) {
    private val em = with(density) { font.toPx() }
    private val gap = maxOf(em * 0.13f, with(density) { 1.5.dp.toPx() })
    private val readingStyle = style.copy(
        fontSize = font * 0.58f,
        lineHeight = font * 0.69f,
        letterSpacing = 0.sp,
    )
    private val labels = rubies.map { measurer.measure(it.text, style = readingStyle, softWrap = false) }
    val height = labels.maxOf { it.size.height } + em * 0.025f
    val bodyStyle = style.copy(
        lineHeight = (maxOf(if (style.lineHeight.isSpecified) style.lineHeight.value else 0f, font.value * 1.34f) +
            font.value * 0.65f).sp,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Bottom, LineHeightStyle.Trim.None),
    )

    fun captions(glyphs: List<LyricGlyph>, layoutWidth: Int): List<LyricCaption> {
        // 先按正文原有的字格和折行定位。注音的长度不参与正文测量。
        val slots = ArrayList<ReadingSlot>(rubies.size)
        var index = 0
        for ((i, ruby) in rubies.withIndex()) {
            while (index < glyphs.size && glyphs[index].end <= ruby.startOffset) index++
            var cursor = index
            while (cursor < glyphs.size && glyphs[cursor].start < ruby.endOffset) {
                val first = glyphs[cursor++]
                while (cursor < glyphs.size && glyphs[cursor].start < ruby.endOffset &&
                    glyphs[cursor].bounds.top == first.bounds.top && glyphs[cursor].rtl == first.rtl
                ) cursor++
                val last = glyphs[cursor - 1]
                val from = ruby.offset(first.start)
                val to = ruby.offset(last.end)
                if (from >= to) continue
                val label = if (from == 0 && to == ruby.text.length) labels[i] else {
                    measurer.measure(ruby.text.substring(from, to), style = readingStyle, softWrap = false)
                }
                val left = minOf(first.bounds.left, last.bounds.left)
                val right = maxOf(first.bounds.right, last.bounds.right)
                if (right <= left) continue
                val bounds = Rect(left, first.bounds.top, right, first.bounds.top + height)
                val words = ruby.independentTiming(from, to, timedBase)
                val timing = if (words.isEmpty()) null else LyricSweep(label, words, em * 0.58f)
                slots.add(ReadingSlot(label, bounds, first, last, timing))
            }
        }

        // 按视觉顺序分配同一排的留白，短注音用不到的空间可以留给相邻长音。
        slots.sortWith(compareBy({ it.cell.top }, { it.cell.left }))
        return slots.mapIndexedNotNull { i, slot ->
            val row = slot.cell.top
            val previous = slots.getOrNull(i - 1)?.takeIf { it.cell.top == row }
            val next = slots.getOrNull(i + 1)?.takeIf { it.cell.top == row }
            val left = previous?.let { boundary(it, slot) } ?: 0f
            val right = next?.let { boundary(slot, it) } ?: layoutWidth.toFloat()
            val center = slot.cell.center.x
            val half = minOf(center - left, right - center, (slot.label.size.width + gap) / 2f)
            if (half <= 0f) return@mapIndexedNotNull null

            // 以原文中心对称收窄，蒙版的裁剪范围也要覆盖借用的留白。
            val bounds = slot.cell.copy(left = center - half, right = center + half)
            val natural = slot.label.size.width.coerceAtLeast(1)
            val scale = minOf(1f, maxOf(half, bounds.width - gap) / natural)
            val origin = Offset(center - slot.label.size.width * scale / 2f, bounds.bottom - slot.label.size.height)
            LyricCaption(slot.label, bounds, origin, scale, slot.first, slot.last, slot.timing)
        }
    }

    private fun boundary(left: ReadingSlot, right: ReadingSlot): Float {
        val middle = (left.cell.right + right.cell.left) / 2f
        val end = left.cell.center.x + (left.label.size.width + gap) / 2f
        val start = right.cell.center.x - (right.label.size.width + gap) / 2f
        return when {
            end < middle && start < middle -> end
            end > middle && start > middle -> start
            else -> middle
        }
    }

    private class ReadingSlot(
        val label: TextLayoutResult,
        val cell: Rect,
        val first: LyricGlyph,
        val last: LyricGlyph,
        val timing: LyricSweep?,
    )
}

internal class LyricCaption(
    val layout: TextLayoutResult,
    val bounds: Rect,
    val origin: Offset,
    val scaleX: Float,
    val base: LyricGlyph,
    val last: LyricGlyph,
    val timing: LyricSweep?,
) {
    fun draw(scope: DrawScope, color: Color) {
        scope.translate(origin.x, origin.y) {
            scale(scaleX, 1f, Offset.Zero) { drawText(layout, color = color) }
        }
    }
}

private fun LyricsPreviewRuby.offset(offset: Int): Int {
    if (offset <= startOffset) return 0
    if (offset >= endOffset) return text.length
    val count = text.codePointCount(0, text.length)
    return text.offsetByCodePoints(0, (offset - startOffset) * count / (endOffset - startOffset))
}

private fun LyricsPreviewRuby.independentTiming(from: Int, to: Int, timedBase: Boolean): List<LyricsPreviewWord> {
    // 同一字音沿用正文扫线。只给显式标出独立时序的读音建立额外轨道。
    val single = words.singleOrNull()
    if (timedBase && (words.isEmpty() || single != null && single.startMs == startMs && single.endMs == endMs)) {
        return emptyList()
    }
    val syllables = when {
        words.isNotEmpty() -> words
        startMs != null && endMs != null -> listOf(LyricsPreviewWord(startMs, endMs, 0, text.length))
        else -> return emptyList()
    }
    if (from == 0 && to == text.length) return syllables
    return syllables.mapNotNull { word ->
        val first = maxOf(from, word.startOffset)
        val last = minOf(to, word.endOffset)
        fun time(offset: Int) = word.startMs +
            (word.endMs - word.startMs) * (offset - word.startOffset) / (word.endOffset - word.startOffset)
        if (last <= first) null else LyricsPreviewWord(time(first), time(last), first - from, last - from)
    }
}
