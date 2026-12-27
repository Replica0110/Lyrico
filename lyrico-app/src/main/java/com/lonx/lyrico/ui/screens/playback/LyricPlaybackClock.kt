package com.lonx.lyrico.ui.screens.playback

import kotlin.math.abs
import kotlin.math.roundToLong

/** Media3 的动态调度会让多个显示帧拿到同一个读数。只平滑界面，定位和重试始终使用原始采样。 */
internal class LyricPlaybackClock {
    var sampleMs = 0L
        private set
    private var sampleNanos = 0L
    private var previousFrameNanos = -1L
    private var displayedMs = 0.0

    fun reset(positionMs: Long): Long {
        sampleMs = positionMs.coerceAtLeast(0L)
        previousFrameNanos = -1L
        return sampleMs
    }

    fun frame(frameNanos: Long, positionMs: Long, durationMs: Long): Long {
        val sample = positionMs.coerceAtLeast(0L)
        val elapsedMs = (frameNanos - previousFrameNanos) / 1_000_000.0
        val restart = previousFrameNanos < 0L || elapsedMs !in 0.0..250.0
        val fresh = sample != sampleMs
        if (restart || fresh) sampleNanos = frameNanos
        val projected = displayedMs + elapsedMs
        val error = sample + (frameNanos - sampleNanos) / 1_000_000.0 - projected
        displayedMs = if (restart || (fresh && abs(error) > 160.0)) {
            sample.toDouble()
        } else {
            // 小幅误差分摊到后续帧，校正速度限制为正常进度的 20%。
            val correction = (error * elapsedMs / 120.0).coerceIn(-elapsedMs * 0.2, elapsedMs * 0.2)
            // 音频缓冲充足时，解码线程可能间隔数百毫秒才更新。卡住时不能让歌词持续空跑。
            (projected + correction).coerceAtMost(sample + 400.0)
        }
        previousFrameNanos = frameNanos
        sampleMs = sample
        val limit = if (durationMs > 0L) maxOf(durationMs, sample) else Long.MAX_VALUE
        return displayedMs.roundToLong().coerceAtMost(limit)
    }
}
