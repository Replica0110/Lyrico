package com.lonx.lyrico.platform.audio

import android.app.Application
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import com.lonx.audiotag.model.AudioTagData
import com.lonx.lyrico.data.song.tag.AudioTagMutationFactory
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.nio.ByteBuffer
import java.nio.ByteOrder

@UnstableApi
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, manifest = Config.NONE)
class PlaybackGainTest {
    @Test
    fun scannerGainIsAppliedOnceAndAlbumUsesItsOwnPeak() {
        val scanner = ReplayGainScanner(RuntimeEnvironment.getApplication())
        val tags = AudioTagData(
            replayGainTrackGain = scanner.formatGain(-12.0, -18.0),
            replayGainTrackPeak = scanner.formatPeak(0.9),
            replayGainAlbumGain = scanner.formatGain(-21.0, -18.0),
            replayGainAlbumPeak = scanner.formatPeak(0.8),
            replayGainReferenceLoudness = scanner.formatReferenceLoudness(-18.0),
        )
        val fields = AudioTagMutationFactory.patch(tags).updates
        assertEquals("-6.00 dB", fields["REPLAYGAIN_TRACK_GAIN"])
        assertEquals("3.00 dB", fields["REPLAYGAIN_ALBUM_GAIN"])
        val gain = PlaybackGain(tags)
        assertEquals(0.501187f, gain.track!!.factor, 0.000001f)
        assertEquals(1.25f, gain.album!!.factor, 0.000001f)
    }

    @Test
    fun missingOrInvalidValuesNeverBorrowTheOtherGain() {
        for (raw in listOf(null, "", "dB", "NaN dB", "Infinity", "-4 LUFS")) {
            val tags = AudioTagData(replayGainTrackGain = raw, replayGainTrackPeak = "2.0")
            assertFalse(PlaybackGain(tags).available)
            val album = PlaybackGain(tags.copy(replayGainAlbumGain = " +6.02 DB ", replayGainAlbumPeak = "0.4"))
            assertNull(album.track)
            assertEquals(2f, album.album!!.factor, 0.001f)
        }
        val track = PlaybackGain(AudioTagData(replayGainTrackGain = "0", replayGainTrackPeak = "1.25"))
        assertNull(track.album)
        assertEquals(0.8f, track.track!!.factor, 0.00001f)
        val missingPeak = PlaybackGain(AudioTagData(replayGainTrackGain = "+200 dB"))
        assertEquals(24.0, missingPeak.track!!.appliedDb, 0.0)
    }

    @Test
    fun stereoOutputRampsInSyncAndFlushUsesTheSelectedGainImmediately() {
        val processor = ReplayGainAudioProcessor()
        processor.target = 0.5f
        processor.configure(AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT))
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)
        fun render(vararg samples: Int): IntArray {
            val input = ByteBuffer.allocateDirect(samples.size * 2).order(ByteOrder.nativeOrder())
            samples.forEach { input.putShort(it.toShort()) }
            input.flip()
            processor.queueInput(input)
            val output = processor.output
            assertEquals(0, input.remaining())
            assertEquals(samples.size * 2, output.remaining())
            return IntArray(samples.size) { output.short.toInt() }
        }
        assertArrayEquals(intArrayOf(3000, -3000), render(6000, -6000))
        processor.target = 1f
        val transition = render(*IntArray(1200) { if (it % 2 == 0) 6000 else -6000 })
        for (i in transition.indices step 2) {
            assertTrue(transition[i] + transition[i + 1] in -1..1)
            if (i > 0) assertTrue(transition[i] >= transition[i - 2])
        }
        assertTrue(transition[0] in 3001..3050)
        assertEquals(6000, transition[958])
        assertArrayEquals(intArrayOf(32767, -32768), render(32767, -32768))
        processor.target = 2f
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)
        assertArrayEquals(intArrayOf(2000, -2000, 32767, -32768), render(1000, -1000, 30000, -30000))
    }
}
