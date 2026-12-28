@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.lonx.lyrico.platform.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import java.nio.ByteBuffer
import kotlin.math.roundToInt

/** 两条解码路径共用 Media3 的 16 位 PCM 输出。切换模式只更新目标增益，不重开音频。 */
internal class ReplayGainAudioProcessor : BaseAudioProcessor() {
    @Volatile var target = 1f
    private var current = 1f

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat =
        if (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT) inputAudioFormat else AudioProcessor.AudioFormat.NOT_SET

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        current = target
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return
        val output = replaceOutputBuffer(inputBuffer.remaining())
        val gain = target
        val channels = inputAudioFormat.channelCount
        // 在帧边界同时调节所有声道，最多用 10 ms 过渡，避免切换时出现爆音。
        if (current != gain) {
            val frames = minOf(inputBuffer.remaining() / inputAudioFormat.bytesPerFrame, inputAudioFormat.sampleRate / 100)
            for (frame in 1..frames) {
                val scale = current + (gain - current) * frame / frames
                repeat(channels) { output.putShort(inputBuffer.short.scaled(scale)) }
            }
            current = gain
        }
        if (gain == 1f) {
            output.put(inputBuffer)
        } else {
            while (inputBuffer.hasRemaining()) output.putShort(inputBuffer.short.scaled(gain))
        }
        output.flip()
    }

    // 峰值标签可能缺失或失准，溢出时饱和，不能让有符号样本翻转。
    private fun Short.scaled(gain: Float): Short =
        (this * gain).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
}
