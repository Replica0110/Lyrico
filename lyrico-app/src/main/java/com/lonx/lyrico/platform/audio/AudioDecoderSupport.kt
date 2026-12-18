package com.lonx.lyrico.platform.audio

import android.media.MediaCodecList
import android.media.MediaFormat
import android.util.Range
import kotlinx.coroutines.CancellationException

/** 仅在完整音轨格式匹配失败后，检查系统解码器声明的采样率范围。 */
internal fun MediaCodecList.diagnoseDecoderMismatch(mimeType: String, format: MediaFormat): AudioDecodeError {
    try {
        val ranges = mutableListOf<Range<Int>>()
        for (codec in codecInfos) {
            if (codec.isEncoder) continue
            val type = codec.supportedTypes.firstOrNull { it.equals(mimeType, ignoreCase = true) } ?: continue
            val rates = codec.getCapabilitiesForType(type).audioCapabilities?.supportedSampleRateRanges
            // 任一解码器的能力未知，就无法断定所有解码器都不支持该采样率。
            if (rates.isNullOrEmpty()) {
                return AudioDecodeError.UnsupportedTrackFormat(mimeType, "No sample rates for ${codec.name}")
            }
            ranges.addAll(rates)
        }
        if (ranges.isEmpty()) return AudioDecodeError.DecoderUnavailable(mimeType)

        if (!format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
            return AudioDecodeError.UnsupportedTrackFormat(mimeType)
        }
        val sampleRateHz = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        if (sampleRateHz <= 0 || ranges.any { it.contains(sampleRateHz) }) {
            return AudioDecodeError.UnsupportedTrackFormat(mimeType)
        }
        return AudioDecodeError.UnsupportedSampleRate(
            mimeType = mimeType,
            sampleRateHz = sampleRateHz,
            maxSampleRateHz = ranges.maxOf { it.upper },
        )
    } catch (error: RuntimeException) {
        if (error is CancellationException) throw error
        return AudioDecodeError.UnsupportedTrackFormat(mimeType, error.toString())
    }
}
