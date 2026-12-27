package com.lonx.lyrico.ui.screens.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class LyricPlaybackClockTest {
    @Test
    fun repeatedAudioSamplesStillAdvanceEveryFrameAt60And120Hz() {
        for (hz in listOf(60, 120)) {
            for (intervalMs in listOf(10L, 125L, 375L)) {
                val clock = LyricPlaybackClock()
                var previous = clock.frame(0L, 1_000L, 0L)
                for (frame in 1..hz * 30) {
                    val nanos = frame * 1_000_000_000L / hz
                    val elapsed = nanos / 1_000_000L
                    val sample = 1_000L + elapsed / intervalMs * intervalMs
                    val position = clock.frame(nanos, sample, 0L)
                    assertEquals(sample, clock.sampleMs)
                    assertTrue(abs(position - previous - 1_000.0 / hz) < 3.0)
                    assertTrue(abs(position - 1_000L - elapsed) <= 1_000L / hz + 1L)
                    previous = position
                }
            }
        }
    }

    @Test
    fun stalledAudioStopsExtrapolatingAndNewSamplesRestoreTheClock() {
        val clock = LyricPlaybackClock()
        repeat(601) { clock.frame(it * 16_000_000L, 5_000L, 0L) }
        assertEquals(5_400L, clock.frame(9_616_000_000L, 5_000L, 0L))
        assertEquals(5_000L, clock.sampleMs)
        assertEquals(5_020L, clock.frame(9_632_000_000L, 5_020L, 0L))
        assertEquals(5_036L, clock.frame(9_648_000_000L, 5_020L, 0L))
    }

    @Test
    fun gapsAndJumpsReanchorAndPredictionsStopAtTheKnownEnd() {
        val clock = LyricPlaybackClock()
        clock.frame(0L, 900L, 1_000L)
        assertEquals(1_000L, clock.frame(130_000_000L, 900L, 1_000L))
        assertEquals(950L, clock.frame(800_000_000L, 950L, 1_000L))
        assertEquals(6_000L, clock.frame(816_000_000L, 6_000L, 0L))
        assertEquals(2_000L, clock.frame(832_000_000L, 2_000L, 0L))
    }
}
