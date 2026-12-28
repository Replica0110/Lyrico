package com.lonx.lyrico.platform.audio

import android.app.Application
import android.content.ComponentName
import android.content.ContextWrapper
import android.content.Intent
import android.content.ServiceConnection
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList
import com.lonx.lyrico.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAudioTrack
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

@UnstableApi
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PreviewPlaybackServiceTest {
    @Test
    fun firstPcmBufferReachesAudioTrackWithGainAppliedOnce() {
        val controller = Robolectric.buildService(PreviewPlaybackService::class.java).create()
        val service = controller.get()
        val binder = service.LocalBinder()
        val gain = ReplayGainAudioProcessor().apply { target = 0.5f }
        val player = binder.open(ComponentName(service, MainActivity::class.java), gain) {}
        val buffers = LinkedBlockingQueue<ByteArray>()
        val listener = ShadowAudioTrack.OnAudioDataWrittenListener { _, bytes, _ -> buffers.add(bytes) }
        ShadowAudioTrack.addAudioDataListener(listener)
        try {
            // 100 ms 双声道 PCM，左右声道电平相反，检查实际输出而非播放器参数。
            val wav = ByteBuffer.allocate(44 + 4800 * 4).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RIFF".toByteArray()).putInt(capacity() - 8).put("WAVEfmt ".toByteArray())
                putInt(16).putShort(1).putShort(2).putInt(48000).putInt(192000).putShort(4).putShort(16)
                put("data".toByteArray()).putInt(4800 * 4)
                repeat(4800) { putShort(6000).putShort(-6000) }
            }
            val file = File(service.cacheDir, "gain.wav").apply { writeBytes(wav.array()) }
            player.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
            player.prepare()
            player.play()
            val main = shadowOf(Looper.getMainLooper())
            val start = System.nanoTime()
            var data = buffers.poll()
            while (data == null) {
                player.playerError?.let { throw it }
                check(System.nanoTime() - start < TimeUnit.SECONDS.toNanos(5)) { "No PCM output" }
                main.idleFor(10, TimeUnit.MILLISECONDS)
                data = buffers.poll(5, TimeUnit.MILLISECONDS)
            }
            // Media3 起播时会淡入，首个缓冲区的正负峰值应各为输入的一半。
            val output = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            val samples = ShortArray(output.remaining()).also { output.get(it) }
            assertEquals(3000, samples.max().toInt())
            assertEquals(-3000, samples.min().toInt())
        } finally {
            ShadowAudioTrack.removeAudioDataListener(listener)
            binder.close(player)
            controller.destroy()
        }
    }

    @Test
    fun rejectedBindingIsUnregisteredExactlyOnce() {
        var unbinds = 0
        val context = object : ContextWrapper(RuntimeEnvironment.getApplication()) {
            override fun bindService(service: Intent, conn: ServiceConnection, flags: Int) = false
            override fun unbindService(conn: ServiceConnection) { unbinds++ }
        }
        val connection = PreviewServiceConnection(context, ComponentName(context, MainActivity::class.java))
        connection.connect(onReady = { error("Unexpected connection") }, onDisconnected = connection::close)
        assertEquals(1, unbinds)
        connection.close()
        assertEquals(1, unbinds)
    }

    @Test
    fun switchingPreviewImmediatelyKeepsTheNewSessionAndOnlyShowsPlayPause() {
        val controller = Robolectric.buildService(PreviewPlaybackService::class.java).create()
        val service = controller.get()
        try {
            val binder = service.LocalBinder()
            val activity = ComponentName(service, MainActivity::class.java)
            val first = binder.open(activity) {}
            val second = binder.open(activity) {}
            binder.close(first)
            shadowOf(Looper.getMainLooper()).idle()
            val session = service.sessions.single()
            assertSame(second, session.player)
            val buttons = PreviewNotificationProvider(service).getMediaButtons(
                session, Player.Commands.Builder().addAllCommands().build(), ImmutableList.of(), true,
            )
            assertEquals(Player.COMMAND_PLAY_PAUSE, buttons.single().playerCommand)
            binder.close(second)
            shadowOf(Looper.getMainLooper()).idle()
            assertTrue(service.sessions.isEmpty())
        } finally {
            controller.destroy()
        }
    }

    @Test
    fun onlyTrustedControllersSeeTheSessionAndTaskRemovalReleasesIt() {
        val controller = Robolectric.buildService(PreviewPlaybackService::class.java).create()
        val service = controller.get()
        try {
            val binder = service.LocalBinder()
            val activity = ComponentName(service, MainActivity::class.java)
            var closed = false
            val player = binder.open(activity) { closed = true }
            shadowOf(Looper.getMainLooper()).idle()
            val session = service.sessions.single()
            assertSame(player, session.player)
            assertEquals(activity, shadowOf(checkNotNull(session.sessionActivity)).savedIntent.component)
            assertNull(service.onGetSession(controllerInfo(trusted = false)))
            assertSame(session, service.onGetSession(controllerInfo(trusted = true)))
            service.onTaskRemoved(null)
            shadowOf(Looper.getMainLooper()).idle()
            assertTrue(closed)
            assertTrue(service.sessions.isEmpty())
        } finally {
            controller.destroy()
        }
    }

    private fun controllerInfo(trusted: Boolean) = MediaSession.ControllerInfo.createTestOnlyControllerInfo(
        "org.example.controller", 1200, 1201, 1, 1, trusted, Bundle.EMPTY, true,
    )
}
