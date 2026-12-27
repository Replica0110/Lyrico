package com.lonx.lyrico.platform.audio

import android.app.Application
import androidx.media3.common.C
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.exoplayer.source.SampleQueue
import androidx.media3.exoplayer.upstream.DefaultAllocator
import androidx.media3.extractor.DefaultExtractorInput
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.SeekMap
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException
import java.nio.ByteBuffer

@UnstableApi
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, manifest = Config.NONE)
class FfmpegPcmSourceTest {
    private val spec = DataSpec.Builder().setUri("content://media/external/audio/media/9").build()
    private val queue = SampleQueue.createWithoutDrm(DefaultAllocator(true, 4096))
    private val maps = mutableListOf<SeekMap>()
    private val extractor = PcmExtractor().apply {
        init(object : ExtractorOutput {
            override fun track(id: Int, type: Int) = queue
            override fun endTracks() = Unit
            override fun seekMap(seekMap: SeekMap) {
                maps.add(seekMap)
            }
        })
    }

    @Test
    fun media3ReceivesPartialLastPacketAndKeepsFirstPacketAfterNonAlignedSeek() {
        val audio = TestDecoder()
        load(audio)
        assertTrue(audio.closed)
        assertEquals(MimeTypes.AUDIO_RAW, queue.upstreamFormat?.sampleMimeType)
        assertEquals(C.ENCODING_PCM_16BIT, queue.upstreamFormat?.pcmEncoding)
        assertEquals(44_100, queue.upstreamFormat?.sampleRate)
        assertEquals(2, queue.upstreamFormat?.channelCount)
        assertEquals(3, queue.writeIndex)
        assertEquals(20_000L, queue.largestQueuedTimestampUs)
        val map = maps.single()
        assertTrue(map.isSeekable)
        assertEquals(25_011L, map.durationUs)

        val next = TestDecoder()
        val timeUs = 21_000L
        val point = map.getSeekPoints(timeUs).first
        assertTrue(point.timeUs < timeUs)
        load(next, point.position, timeUs)
        assertEquals(926L, next.seekFrame)
        assertEquals(1, queue.writeIndex)
        assertEquals(timeUs, queue.largestQueuedTimestampUs)
        assertTrue(next.closed)
    }

    @Test
    fun unknownLengthDoesNotTruncateAudioAndCorrectsDurationAtEof() {
        for (estimate in listOf(10_000L, 50_000L, 0L)) {
            maps.clear()
            load(TestDecoder(frameCount = 0, durationUs = estimate))
            assertEquals(3, queue.writeIndex)
            assertEquals(2, maps.size)
            assertEquals(if (estimate > 0) estimate else C.TIME_UNSET, maps.first().durationUs)
            assertTrue(maps.first().isSeekable)
            assertEquals(25_011L, maps.last().durationUs)
        }
    }

    @Test
    fun boundedReadCanResumeWithinAFrameAndClosesOnOpenFailure() {
        val audio = TestDecoder()
        val source = FfmpegPcmSource { audio }
        val bytes = ByteArray(5)
        try {
            assertEquals(5L, source.open(spec.subrange(16L + 9, 5)))
            assertEquals(2L, audio.seekFrame)
            assertEquals(5, source.read(bytes, 0, 5))
            assertArrayEquals(byteArrayOf(9, 10, 11, 12, 13), bytes)
            assertEquals(C.RESULT_END_OF_INPUT, source.read(bytes, 0, 5))
        } finally {
            source.close()
        }
        assertTrue(audio.closed)
        val invalid = TestDecoder()
        assertThrows(IOException::class.java) {
            FfmpegPcmSource { invalid }.open(spec.subrange(1_000_000))
        }
        assertTrue(invalid.closed)
    }

    private fun load(audio: TestDecoder, position: Long = 0, timeUs: Long = 0) {
        val source = FfmpegPcmSource { audio }
        try {
            val length = source.open(spec.subrange(position))
            val end = if (length < 0) length else position + length
            val input = DefaultExtractorInput(source, position, end)
            queue.reset()
            queue.setStartTimeUs(timeUs)
            extractor.seek(position, timeUs)
            val holder = PositionHolder()
            repeat(100) {
                if (extractor.read(input, holder) == Extractor.RESULT_END_OF_INPUT) return
            }
            error("Extractor failed to reach EOF")
        } finally {
            source.close()
        }
    }

    private class TestDecoder(
        override val frameCount: Long = 1_103L,
        override val durationUs: Long = 25_011L,
    ) : PcmDecoder {
        override val sampleRate = 44_100
        override val channels = 2
        var closed = false
        var seekFrame = 0L
        private var offset = 0
        private val data = ByteArray(1_103 * 4) { it.toByte() }

        override fun seekToFrame(frame: Long) {
            seekFrame = frame
            offset = frame.toInt() * 4
        }

        override fun read(): ByteBuffer? {
            if (offset >= data.size) return null
            val size = minOf(127 * 4, data.size - offset)
            return ByteBuffer.wrap(data, offset, size).also { offset += size }
        }

        override fun close() {
            closed = true
        }
    }
}
