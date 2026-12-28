package com.lonx.lyrico.platform.audio

import com.lonx.audiotag.model.AudioTagData
import kotlin.math.log10
import kotlin.math.pow

/** 增益标签已经包含扫描时的目标响度。试听不再叠加参考响度或当前扫描设置。 */
internal class PlaybackGain(trackGain: String?, trackPeak: String?, albumGain: String?, albumPeak: String?) {
    constructor(tags: AudioTagData?) : this(
        tags?.replayGainTrackGain, tags?.replayGainTrackPeak, tags?.replayGainAlbumGain, tags?.replayGainAlbumPeak,
    )

    val track = level(trackGain, trackPeak)
    val album = level(albumGain, albumPeak)
    val available get() = track != null || album != null

    class Level(val tagDb: Double, val appliedDb: Double) {
        val factor = 10.0.pow(appliedDb / 20.0).toFloat()
    }

    private fun level(gain: String?, peak: String?): Level? {
        val value = gain?.trim() ?: return null
        val db = (if (value.endsWith("dB", ignoreCase = true)) value.dropLast(2).trimEnd() else value)
            .toDoubleOrNull()?.takeIf { it.isFinite() } ?: return null
        val amplitude = peak?.trim()?.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
        // 峰值是线性幅度，真实峰值可能大于 1。缺失时限制异常标签的放大量。
        val ceiling = if (amplitude != null) -20.0 * log10(amplitude) else 24.0
        return Level(db, minOf(db, ceiling)).takeIf { it.factor.isFinite() && it.factor > 0f }
    }
}
