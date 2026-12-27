@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.lonx.lyrico.platform.audio

import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSourceException
import androidx.media3.datasource.DataSpec
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import androidx.media3.extractor.ConstantBitrateSeekMap
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorInput
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.TrackOutput
import java.io.IOException
import java.nio.ByteBuffer

internal interface PcmDecoder : AutoCloseable {
    val sampleRate: Int
    val channels: Int
    val frameCount: Long
    val durationUs: Long
    fun seekToFrame(frame: Long)
    fun read(): ByteBuffer?
}

internal fun ffmpegMediaSourceFactory(context: Context): ProgressiveMediaSource.Factory =
    ProgressiveMediaSource.Factory(
        DataSource.Factory {
            FfmpegPcmSource { uri -> FfmpegAudioDecoder(context, uri.toString(), pcm16 = true) }
        },
        ExtractorsFactory { arrayOf(PcmExtractor()) },
    ).setLoadErrorHandlingPolicy(object : DefaultLoadErrorHandlingPolicy() {
        // 重新定位失败时让预览从目标时间重试，不能沿用上一次加载留下的字节位置。
        override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo) = C.TIME_UNSET
    })

// Media3 按解码后的字节位置加载与限流。流开头只传采样率、声道数和时长，之后是交错 S16LE。
// 采样数未知时保留估算时长用于定位，不能拿估算值截断变码率 AAC。
private const val HEADER_BYTES = 16

internal class FfmpegPcmSource(private val openDecoder: (Uri) -> PcmDecoder) : BaseDataSource(false) {
    private var decoder: PcmDecoder? = null
    private var uri: Uri? = null
    private var pending: ByteBuffer? = null
    private var remaining = 0L

    override fun getUri(): Uri? = uri

    override fun open(dataSpec: DataSpec): Long {
        transferInitializing(dataSpec)
        try {
            val audio = openDecoder(dataSpec.uri)
            decoder = audio
            val frameBytes = audio.channels * 2
            val position = dataSpec.position
            val size = if (audio.frameCount > 0) HEADER_BYTES + audio.frameCount * frameBytes else C.LENGTH_UNSET.toLong()
            if (size != C.LENGTH_UNSET.toLong() && position > size) {
                throw DataSourceException(PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE)
            }
            if (position < HEADER_BYTES) {
                pending = ByteBuffer.allocate(HEADER_BYTES).apply {
                    putInt(audio.sampleRate)
                    putInt(audio.channels)
                    putLong(audio.durationUs)
                    position(position.toInt())
                }
            } else {
                val offset = position - HEADER_BYTES
                audio.seekToFrame(offset / frameBytes)
                val skip = (offset % frameBytes).toInt()
                if (skip > 0) pending = audio.read()?.apply { position(position() + skip) }
            }
            remaining = when {
                dataSpec.length != C.LENGTH_UNSET.toLong() -> dataSpec.length
                size != C.LENGTH_UNSET.toLong() -> size - position
                else -> C.LENGTH_UNSET.toLong()
            }
            uri = dataSpec.uri
            transferStarted(dataSpec)
            return remaining
        } catch (error: Exception) {
            close()
            if (error is IOException) throw error
            throw IOException("Could not open audio for FFmpeg", error)
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (remaining == 0L) return C.RESULT_END_OF_INPUT
        val block = pending ?: checkNotNull(decoder).read() ?: return C.RESULT_END_OF_INPUT
        var count = minOf(length, block.remaining())
        if (remaining >= 0) {
            count = minOf(count.toLong(), remaining).toInt()
            remaining -= count
        }
        block.get(buffer, offset, count)
        pending = block.takeIf { it.hasRemaining() }
        bytesTransferred(count)
        return count
    }

    override fun close() {
        pending = null
        decoder?.close()
        decoder = null
        if (uri != null) {
            uri = null
            transferEnded()
        }
    }
}

/** 以约 10ms 为单位提交给 Media3，缓存内跳转也能贴近歌词时间戳。 */
internal class PcmExtractor : Extractor {
    private lateinit var output: ExtractorOutput
    private lateinit var track: TrackOutput
    private var bytesPerSecond = 0
    private var frameBytes = 0
    private var packetBytes = 0
    private var queued = 0
    private var startPosition = HEADER_BYTES.toLong()
    private var startTimeUs = 0L

    override fun sniff(input: ExtractorInput) = true // Only paired with FfmpegPcmSource.

    override fun init(output: ExtractorOutput) {
        this.output = output
        track = output.track(0, C.TRACK_TYPE_AUDIO)
        output.endTracks()
    }

    override fun seek(position: Long, timeUs: Long) {
        queued = 0
        // 定位会向下对齐到采样帧，沿用播放器请求的时间以免首包被 SampleQueue 丢弃。
        startPosition = maxOf(position, HEADER_BYTES.toLong())
        startTimeUs = timeUs
    }

    override fun read(input: ExtractorInput, seekPosition: PositionHolder): Int {
        if (input.position == 0L) {
            val header = ByteBuffer.allocate(HEADER_BYTES)
            input.readFully(header.array(), 0, HEADER_BYTES)
            val rate = header.int
            val channels = header.int
            val estimateUs = header.long
            frameBytes = channels * 2
            bytesPerSecond = rate * frameBytes
            packetBytes = (rate / 100).coerceAtLeast(1) * frameBytes
            publishSeekMap(input.length, estimateUs)
            track.format(
                Format.Builder()
                    .setSampleMimeType(MimeTypes.AUDIO_RAW)
                    .setChannelCount(channels)
                    .setSampleRate(rate)
                    .setPcmEncoding(C.ENCODING_PCM_16BIT)
                    .setMaxInputSize(packetBytes)
                    .build()
            )
            return Extractor.RESULT_CONTINUE
        }
        val count = track.sampleData(input, packetBytes - queued, true)
        if (count != C.RESULT_END_OF_INPUT) queued += count
        if (queued == packetBytes || (count == C.RESULT_END_OF_INPUT && queued > 0)) {
            val startByte = input.position - startPosition - queued
            val timeUs = startTimeUs + startByte * C.MICROS_PER_SECOND / bytesPerSecond
            track.sampleMetadata(timeUs, C.BUFFER_FLAG_KEY_FRAME, queued, 0, null)
            queued = 0
        }
        if (count != C.RESULT_END_OF_INPUT) return Extractor.RESULT_CONTINUE
        if (input.length == C.LENGTH_UNSET.toLong() && input.position > startPosition) {
            publishSeekMap(input.position)
        }
        return Extractor.RESULT_END_OF_INPUT
    }

    private fun publishSeekMap(length: Long, estimateUs: Long = 0L) {
        val estimated = length == C.LENGTH_UNSET.toLong()
        output.seekMap(object : ConstantBitrateSeekMap(
            length, HEADER_BYTES.toLong(), bytesPerSecond * 8, frameBytes, true, estimated,
        ) {
            override fun getDurationUs(): Long =
                if (estimated && estimateUs > 0) estimateUs else super.getDurationUs()
        })
    }

    override fun release() = Unit
}
