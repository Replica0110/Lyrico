package com.lonx.lyrico.ui.screens.playback.lyrics

import android.icu.text.BreakIterator
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.ResolvedTextDirection
import com.lonx.lyrico.domain.lyrics.LyricsPreviewWord
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToLong

/** 同一时标内的字素使用各自的字形中心。换行、RTL 只改变显示坐标，游标始终沿阅读顺序前进。 */
internal class LyricGlyph(
    val start: Int,
    val end: Int,
    val bounds: Rect,
    val rtl: Boolean,
    val distance: Float,
    val index: Int,
) {
    val limit = distance + bounds.width

    fun screenX(cursor: Float): Float =
        if (rtl) bounds.right - (cursor - distance) else bounds.left + (cursor - distance)
}

/** 基于 Replica0110/karaokelyrics 的扁平像素轨道和余弦窗口，形状、距离和时间曲线只在排版时计算。 */
internal class LyricSweep(layout: TextLayoutResult, words: List<LyricsPreviewWord>, em: Float) {
    val glyphs = layout.lyricGlyphs(em * 0.22f)
    val width = glyphs.lastOrNull()?.limit ?: 0f
    private val rows = glyphs.distinctBy { it.bounds.top }
    private val times = LongArray(words.size * 2)
    private val distances = FloatArray(times.size)
    private val speeds = FloatArray(times.size)
    private val liftStarts = LongArray(glyphs.size)
    private val liftEnds = LongArray(glyphs.size)
    private var size = 0

    init {
        val offsets = FloatArray(layout.layoutInput.text.length + 1)
        for (glyph in glyphs) {
            for (i in glyph.start..glyph.end) {
                offsets[i] = glyph.distance + glyph.bounds.width * (i - glyph.start) / (glyph.end - glyph.start)
            }
        }
        fun point(time: Long, distance: Float) {
            times[size] = time
            distances[size] = distance
            if (size > 0) speeds[size] = (distance - distances[size - 1]) / (time - times[size - 1]).coerceAtLeast(1L)
            size++
        }
        for (word in words) {
            if (word.endMs <= word.startMs) continue
            if (size == 0 || word.startMs > times[size - 1]) point(word.startMs, offsets[word.startOffset])
            if (word.endMs > times[size - 1]) point(word.endMs, offsets[word.endOffset])
        }
        if (size > 1) {
            speeds[0] = speeds[1]
            // 调和平均速度让相邻时标处的速度连续。停顿两端的速度为零，长音不会被短音带过头。
            for (i in 1 until size - 1) {
                val before = speeds[i]
                val after = speeds[i + 1]
                speeds[i] = if (before > 0f && after > 0f) 2f * before * after / (before + after) else 0f
            }
            // 上浮与扫色共用原时标，却不跟随扫色的边缘加速或字间微小停顿。
            // 按每个字形占用的实际宽度分配时间，相邻窗口重叠，短音也能自然承接。
            for (glyph in glyphs) {
                val start = timeAt(glyph.distance, entering = true)
                val end = timeAt(glyph.limit, entering = false)
                val duration = (end - start).coerceAtLeast(1L)
                val lead = (duration * 0.4).roundToLong().coerceIn(56L, 240L)
                val tail = (duration * 0.23).roundToLong().coerceIn(32L, 135L)
                liftStarts[glyph.index] = maxOf(times[0], start - lead)
                liftEnds[glyph.index] = minOf(times[size - 1], end + tail)
            }
        }
    }

    // 同一位置若对应一段休止，前一字取休止开始，后一字取休止结束。
    private fun timeAt(distance: Float, entering: Boolean): Long {
        var low = 0
        var high = size
        while (low < high) {
            val i = (low + high) ushr 1
            if (distances[i] < distance || entering && distances[i] == distance) low = i + 1 else high = i
        }
        if (low == 0) return times[0]
        if (low == size) return times[size - 1]
        val fraction = (distance - distances[low - 1]) / (distances[low] - distances[low - 1])
        return times[low - 1] + ((times[low] - times[low - 1]) * fraction.toDouble()).roundToLong()
    }

    fun distanceAt(now: Long): Float {
        if (size == 0 || now <= times[0]) return 0f
        if (now >= times[size - 1]) return width
        val index = times.binarySearch(now, toIndex = size)
        if (index >= 0) return distances[index]
        val i = -index - 2
        val duration = (times[i + 1] - times[i]).toFloat()
        val t = (now - times[i]) / duration
        val delta = distances[i + 1] - distances[i]
        val tangent = (1f - t) * speeds[i] - t * speeds[i + 1]
        return distances[i] + delta * t * t * (3f - 2f * t) + duration * t * (1f - t) * tangent
    }

    fun rowTop(now: Long): Float {
        val index = rows.binarySearchBy(distanceAt(now)) { it.distance }
        return rows.getOrNull(if (index < 0) -index - 2 else index)?.bounds?.top ?: 0f
    }

    // 只在整句首尾收束柔边。跨字、跨词、跨行都沿用同一个窗口。
    fun cursor(distance: Float, radius: Float): Float {
        val span = minOf(radius * 2f, width).coerceAtLeast(0.01f)
        fun edge(x: Float): Float {
            val t = (1f - x / span).coerceIn(0f, 1f)
            return radius * t * t
        }
        return distance - edge(distance) + edge(width - distance)
    }

    fun liftAt(now: Long, first: LyricGlyph, last: LyricGlyph = first): Float {
        val start = liftStarts[first.index]
        val end = liftEnds[last.index]
        if (now <= start) return 0f
        if (now >= end) return 1f
        val phase = (now - start).toDouble() / (end - start)
        return (0.5 - 0.5 * cos(phase * PI)).toFloat()
    }
}

private fun TextLayoutResult.lyricGlyphs(rowGap: Float): List<LyricGlyph> = buildList {
    val text = layoutInput.text.text
    val breaks = BreakIterator.getCharacterInstance(Locale.ROOT).apply { setText(text) }
    var start = breaks.first()
    var end = breaks.next()
    while (end != BreakIterator.DONE) {
        val rtl = getBidiRunDirection(start) == ResolvedTextDirection.Rtl
        val initial = getBoundingBox(start)
        var left = initial.left
        var right = initial.right
        for (offset in start + 1 until end) {
            val box = getBoundingBox(offset)
            left = minOf(left, box.left)
            right = maxOf(right, box.right)
        }
        val previous = lastOrNull()
        val newRow = previous != null && previous.bounds.top != initial.top
        var distance = (previous?.limit ?: 0f) + if (newRow) rowGap else 0f
        // 连接字母、合字以及同一字形的零宽部分不能在抬升时被切开。
        if (previous != null && !newRow && previous.rtl == rtl &&
            (right <= left || minOf(previous.bounds.right, right) - maxOf(previous.bounds.left, left) > 0.5f ||
                text.joinsAt(start))
        ) {
            left = minOf(left, previous.bounds.left)
            right = maxOf(right, previous.bounds.right)
            start = previous.start
            distance = previous.distance
            removeAt(lastIndex)
        }
        add(LyricGlyph(start, end, Rect(left, initial.top, right, initial.bottom), rtl, distance, size))
        start = end
        end = breaks.next()
    }
}

private fun String.joinsAt(offset: Int): Boolean {
    if (this[offset - 1] == 'f' && this[offset] in "fil") return true
    val code = codePointAt(offset)
    return Character.isLetter(code) && Character.isLetter(codePointBefore(offset)) &&
        Character.getDirectionality(code) == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC
}
