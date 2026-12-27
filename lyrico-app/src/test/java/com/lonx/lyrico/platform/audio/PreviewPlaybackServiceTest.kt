package com.lonx.lyrico.platform.audio

import android.app.Application
import android.content.ComponentName
import android.content.ContextWrapper
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.Looper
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

@UnstableApi
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PreviewPlaybackServiceTest {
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
