@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.lonx.lyrico.platform.audio

import android.app.PendingIntent
import android.content.ComponentName
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Binder
import android.os.IBinder
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommands
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

private const val BIND_PREVIEW = "com.lonx.lyrico.action.BIND_PREVIEW"

/** 只允许应用内的本地连接选择文件。系统媒体控制端只能控制已经打开的单曲。 */
internal val previewPlayerCommands = Player.Commands.Builder().addAll(
    Player.COMMAND_PLAY_PAUSE,
    Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM,
    Player.COMMAND_GET_CURRENT_MEDIA_ITEM,
    Player.COMMAND_GET_TIMELINE,
    Player.COMMAND_GET_METADATA,
    Player.COMMAND_GET_AUDIO_ATTRIBUTES,
).build()

private object PreviewSessionCallback : MediaSession.Callback {
    override fun onConnectAsync(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
    ): ListenableFuture<MediaSession.ConnectionResult> {
        val result = if (controller.isTrusted) {
            MediaSession.ConnectionResult.AcceptedResultBuilder(session, controller)
                .setAvailableSessionCommands(SessionCommands.EMPTY)
                .setAvailablePlayerCommands(previewPlayerCommands)
                .build()
        } else MediaSession.ConnectionResult.reject()
        return Futures.immediateFuture(result)
    }
}

// Android 12 及以下默认通知直接读取 ExoPlayer 的命令，单曲也可能显示“上一首”。
internal class PreviewNotificationProvider(context: Context) : DefaultMediaNotificationProvider(context) {
    public override fun getMediaButtons(
        session: MediaSession,
        playerCommands: Player.Commands,
        mediaButtonPreferences: ImmutableList<CommandButton>,
        showPauseButton: Boolean,
    ) = super.getMediaButtons(session, previewPlayerCommands, mediaButtonPreferences, showPauseButton)
}

class PreviewPlaybackService : MediaSessionService() {
    private var nextSessionId = 0
    private var session: MediaSession? = null
    private var onClosed: (() -> Unit)? = null

    override fun onCreate() {
        super.onCreate()
        setMediaNotificationProvider(PreviewNotificationProvider(this))
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        session?.takeIf { controllerInfo.isTrusted }

    override fun onBind(intent: Intent?): IBinder? {
        val binder = super.onBind(intent)
        return if (intent?.action == BIND_PREVIEW) LocalBinder() else binder
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        // 试听只随当前预览存活，不在进程被回收后重建空服务。
        return START_NOT_STICKY
    }

    internal inner class LocalBinder : Binder() {
        fun open(
            activity: ComponentName,
            gain: ReplayGainAudioProcessor? = null,
            disconnected: () -> Unit,
        ): ExoPlayer {
            releaseSession()
            val player = ExoPlayer.Builder(this@PreviewPlaybackService)
                .apply {
                    if (gain != null) setRenderersFactory(PreviewRenderers(this@PreviewPlaybackService, gain))
                }
                .setAudioAttributes(AudioAttributes.DEFAULT, true)
                .setHandleAudioBecomingNoisy(true)
                .setWakeMode(C.WAKE_MODE_LOCAL)
                .build()
            try {
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .build()
                val intent = Intent().setComponent(activity)
                    .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                val returnToPreview = PendingIntent.getActivity(
                    this@PreviewPlaybackService, 0, intent, PendingIntent.FLAG_IMMUTABLE,
                )
                val mediaSession = MediaSession.Builder(this@PreviewPlaybackService, player)
                    // 旧会话的通知控制端异步断开，快速切歌时不能复用其 ID。
                    .setId("preview-${nextSessionId++}")
                    .setSessionActivity(returnToPreview)
                    .setCallback(PreviewSessionCallback)
                    .build()
                session = mediaSession
                addSession(mediaSession)
                onClosed = disconnected
                return player
            } catch (error: RuntimeException) {
                session?.release()
                session = null
                player.release()
                throw error
            }
        }

        fun close(player: Player) {
            if (session?.player !== player) return
            releaseSession()
            stopSelf()
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        releaseSession()
        stopSelf()
    }

    override fun onDestroy() {
        releaseSession()
        super.onDestroy()
    }

    private fun releaseSession() {
        val current = session ?: return
        val disconnected = onClosed
        session = null
        onClosed = null
        val player = current.player
        current.release()
        disconnected?.invoke()
        player.release()
    }
}

private class PreviewRenderers(context: Context, private val gain: ReplayGainAudioProcessor) :
    DefaultRenderersFactory(context) {
    override fun buildAudioSink(context: Context, enableFloatOutput: Boolean, enablePlaybackParams: Boolean) =
        DefaultAudioSink.Builder(context)
            .setEnableAudioOutputPlaybackParameters(enablePlaybackParams)
            .setAudioProcessors(arrayOf(gain))
            .build()
}

internal interface PreviewSession : AutoCloseable {
    fun setGain(factor: Float)
    fun connect(onReady: (Player) -> Unit, onDisconnected: () -> Unit)
    fun load(item: MediaItem, positionMs: Long, useFfmpeg: Boolean)
}

/** 应用进程内绑定。播放开始后由 MediaSessionService 管理前台通知和媒体按键。 */
internal class PreviewServiceConnection(
    private val context: Context,
    private val activity: ComponentName,
) : PreviewSession, ServiceConnection {
    private var needsUnbind = false
    private var binder: PreviewPlaybackService.LocalBinder? = null
    private var player: ExoPlayer? = null
    private var ready: ((Player) -> Unit)? = null
    private var disconnected: (() -> Unit)? = null
    private var gain: ReplayGainAudioProcessor? = null

    override fun setGain(factor: Float) {
        val processor = gain ?: ReplayGainAudioProcessor().also { gain = it }
        processor.target = factor
    }

    override fun connect(onReady: (Player) -> Unit, onDisconnected: () -> Unit) {
        ready = onReady
        disconnected = onDisconnected
        val intent = Intent(context, PreviewPlaybackService::class.java).setAction(BIND_PREVIEW)
        val accepted = context.bindService(intent, this, Context.BIND_AUTO_CREATE)
        // 即使系统拒绝绑定，客户端仍须在 close 时取消注册。
        needsUnbind = true
        if (!accepted) onDisconnected()
    }

    override fun onServiceConnected(name: ComponentName, service: IBinder) {
        if (!needsUnbind) return
        val local = service as PreviewPlaybackService.LocalBinder
        val current = try {
            local.open(activity, gain) { disconnected?.invoke() }
        } catch (_: RuntimeException) {
            disconnected?.invoke()
            return
        }
        binder = local
        player = current
        ready?.invoke(current)
        ready = null
    }

    override fun onServiceDisconnected(name: ComponentName) { disconnected?.invoke() }
    override fun onBindingDied(name: ComponentName) { disconnected?.invoke() }
    override fun onNullBinding(name: ComponentName) { disconnected?.invoke() }

    override fun load(item: MediaItem, positionMs: Long, useFfmpeg: Boolean) {
        val current = checkNotNull(player)
        val scheme = item.localConfiguration?.uri?.scheme
        require(scheme == ContentResolver.SCHEME_CONTENT || scheme == ContentResolver.SCHEME_FILE)
        if (useFfmpeg) {
            current.setMediaSource(ffmpegMediaSourceFactory(context).createMediaSource(item), positionMs)
        } else {
            current.setMediaItem(item, positionMs)
        }
        current.prepare()
    }

    override fun close() {
        ready = null
        disconnected = null
        player?.let { binder?.close(it) }
        player = null
        binder = null
        if (needsUnbind) {
            needsUnbind = false
            context.unbindService(this)
        }
    }
}
