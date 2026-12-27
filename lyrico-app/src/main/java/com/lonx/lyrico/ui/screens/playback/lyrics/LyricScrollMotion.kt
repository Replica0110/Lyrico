package com.lonx.lyrico.ui.screens.playback.lyrics

import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.lazy.LazyLayoutScrollScope
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import com.lonx.lyrico.domain.lyrics.LyricsPreviewTimeline
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sign

internal data class LyricScrollTarget(
    val index: Int,
    val next: Int,
    val gapMs: Long?,
    val wrappedTop: Int?,
    val scrubbing: Boolean,
    val fraction: Float,
) {
    // 拖动时按相邻时间戳之间的进度连续移动，松手后仍对准当前句。超长句只跟随正文换行。
    fun offset(layout: LazyListLayoutInfo, row: LazyListItemInfo?): Int {
        if (row == null) return wrappedTop ?: 0
        val available = layout.viewportSize.height - layout.beforeContentPadding
        val overflow = (row.size - available).coerceIn(0, wrappedTop ?: layout.beforeContentPadding)
        if (wrappedTop != null || fraction == 0f) return overflow
        val height = if (next == index + 1) row.size else {
            layout.visibleItemsInfo.sumOf { if (it.index in index until next) it.size else 0 }
        }
        return overflow + ((height - overflow).coerceIn(0, available) * fraction).roundToInt()
    }
}

internal fun LyricsPreviewTimeline.scrollTarget(
    index: Int,
    wrappedTop: Int?,
    scrubMs: Long?,
): LyricScrollTarget {
    val start = lines[index].startMs
    var next = index + 1
    while (lines.getOrNull(next)?.startMs == start) next++
    val gap = lines.getOrNull(next)?.startMs?.minus(start)
    val fraction = if (scrubMs == null || gap == null || gap <= 0L) 0f
    else ((scrubMs - start).toFloat() / gap).coerceIn(0f, 1f)
    return LyricScrollTarget(index, next, gap, wrappedTop, scrubMs != null, fraction)
}

/** 使用临界阻尼的解析解，方向改变时不让上一帧的惯性把列表带得更远。 */
private class LyricScrollSpring {
    private var velocity = 0f

    fun advance(distance: Float, seconds: Float, frequency: Float): Float {
        if (velocity * distance <= 0f) velocity = 0f
        val slope = distance * frequency - velocity
        val decay = exp(-frequency * seconds)
        velocity = (velocity + frequency * seconds * slope) * decay
        val remaining = (distance + seconds * slope) * decay
        if (remaining * distance <= 0f || abs(remaining) < 0.75f) {
            velocity = 0f
            return distance
        }
        return distance - remaining
    }
}

/** 一个滚动会话逐帧追踪最新焦点，静止后交还列表，等下一次时间戳或换行变化唤醒。 */
internal class LyricScrollMotion {
    private var anchor by mutableIntStateOf(0)
    private val delays = Array(5) { mutableFloatStateOf(0f) }
    private var wasScrubbing = false

    fun shift(index: Int): Float {
        val order = index - anchor
        if (order == 0) return 0f
        val lag = delays[minOf(abs(order), delays.size) - 1].floatValue
        return if (order * lag > 0f) lag else 0f
    }

    suspend fun follow(list: LazyListState, scale: Float, target: () -> LyricScrollTarget) {
        // 注音、翻译展开时上方几行的高度仍在变化，即使播放暂停也要把目标句带回原位。
        snapshotFlow {
            val goal = target()
            val row = list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == goal.index }
            Triple(goal, row?.offset, row?.size)
        }.collect {
            try {
                list.scroll { settle(list, scale, target) }
            } catch (_: CancellationException) {
                // 用户触摸能中断当前的滚动，组件退出则继续向外传递取消。
                currentCoroutineContext().ensureActive()
            } finally {
                for (delay in delays) delay.floatValue = 0f
            }
        }
    }

    private suspend fun ScrollScope.settle(list: LazyListState, scale: Float, target: () -> LyricScrollTarget) {
        val placement = LazyLayoutScrollScope(list, this)
        var spring = LyricScrollSpring()
        var previousFrame = -1L
        var distantSince = -1L
        var settlingSeek = wasScrubbing
        while (true) {
            val frame = withFrameNanos { it }
            val goal = target()
            wasScrubbing = goal.scrubbing
            val layout = list.layoutInfo
            if (goal.index !in 0 until layout.totalItemsCount || layout.viewportSize.height <= 0) break
            val row = layout.visibleItemsInfo.firstOrNull { it.index == goal.index }
            val offset = goal.offset(layout, row)
            if (scale <= 0f) {
                placement.snapToItem(goal.index, offset)
                break
            }
            val seconds = if (previousFrame < 0L) 1f / 60f
            else ((frame - previousFrame) / 1e9f).coerceIn(0f, 0.05f)
            previousFrame = frame
            val dt = seconds / scale
            val height = layout.viewportSize.height
            val distance = row?.let { (it.offset + offset).toFloat() }
            if (distance == null || abs(distance) > height) {
                val direction = distance?.sign ?: if (goal.index < list.firstVisibleItemIndex) -1f else 1f
                // 连续跨屏拖动时只处理最近的落点。先沿手势方向起步，再从目标附近减速。
                if (distantSince < 0L) distantSince = frame
                if (goal.scrubbing && frame - distantSince < 64_000_000L) {
                    scrollBy(direction * height * seconds * 1.6f)
                    continue
                }
                placement.snapToItem(goal.index, offset - (direction * height * 0.16f).roundToInt())
                if (list.layoutInfo.visibleItemsInfo.none { it.index == goal.index }) break
                spring = LyricScrollSpring()
                settlingSeek = true
                distantSince = -1L
                continue
            }
            distantSince = -1L
            if (goal.scrubbing) settlingSeek = true
            val frequency = when {
                goal.scrubbing -> 34f
                settlingSeek || goal.wrappedTop != null -> 22f
                // 约六个时间常数后已走完 98%，短句在下一句到来前收稳。
                else -> 6f / ((goal.gapMs ?: 1_000L) * 0.00078f).coerceIn(0.16f, 0.55f)
            }
            val delta = spring.advance(distance, dt, frequency)
            val moved = if (delta == 0f) 0f else scrollBy(delta)
            anchor = goal.index
            val stagger = !settlingSeek && goal.wrappedTop == null
            val trailing = trail(if (stagger) moved else 0f, dt, height * 0.09f)
            if (abs(delta - moved) > 0.5f || (delta == distance && !trailing)) break
        }
    }

    // 每一行跟随前一行的实际位移。仅绘制阶段读取，不靠排队启动多段延时动画。
    private fun trail(moved: Float, seconds: Float, limit: Float): Boolean {
        val decay = exp(-seconds / 0.032f)
        var previous = 0f
        var trailing = false
        for (delay in delays) {
            val offset = previous + (delay.floatValue + moved - previous) * decay
            previous = if (abs(offset) < 0.4f) 0f else offset.coerceIn(-limit, limit)
            delay.floatValue = previous
            if (previous != 0f) trailing = true
        }
        return trailing
    }
}
