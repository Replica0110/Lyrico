package com.lonx.lyrico.ui.screens.playback

import android.content.ComponentName
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import com.lonx.lyrico.MainActivity
import com.lonx.lyrico.platform.audio.PlaybackGain
import com.lonx.lyrico.platform.audio.PreviewServiceConnection
import com.lonx.lyrico.platform.audio.PreviewSession

@Composable
internal fun rememberLyricsPreviewPlayback(
    show: Boolean,
    songFileUri: String,
    durationMs: Long,
    metadata: MediaMetadata,
    gain: PlaybackGain?,
): LyricsPreviewPlayback {
    val context = LocalContext.current.applicationContext
    val activity = LocalActivity.current
    val holder = viewModel { PreviewPlaybackViewModel() }
    val playback = remember(holder, show, songFileUri) {
        val component = activity?.componentName ?: ComponentName(context, MainActivity::class.java)
        holder.current?.takeIf { show && it.songFileUri == songFileUri }
            ?: LyricsPreviewPlayback(songFileUri, durationMs, gain) { PreviewServiceConnection(context, component) }
    }
    DisposableEffect(show, playback) {
        if (show) holder.open(playback) else holder.close()
        onDispose {
            if (show && activity?.isChangingConfigurations != true) holder.close()
        }
    }
    if (show) {
        SideEffect { playback.updateMetadata(metadata) }
        val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
        // 后台保留系统媒体会话，只有界面可见时才逐帧刷新歌词。
        if (lifecycle.isAtLeast(Lifecycle.State.STARTED)) {
            LaunchedEffect(playback, playback.isAdvancing) {
                playback.updatePosition()
                while (playback.isAdvancing) withFrameNanos { playback.updateFrame(it) }
            }
        }
    }
    return playback
}

internal class PreviewPlaybackViewModel : ViewModel() {
    var current: LyricsPreviewPlayback? = null
        private set

    fun open(playback: LyricsPreviewPlayback) {
        if (current === playback) return
        close()
        current = playback
        playback.onStart()
        playback.togglePlayback()
    }

    fun close() {
        current?.onStop()
        current = null
    }

    override fun onCleared() = close()
}

@Stable
internal class LyricsPreviewPlayback(
    val songFileUri: String,
    durationMs: Long,
    val gain: PlaybackGain? = null,
    private val createSession: () -> PreviewSession,
) {
    var positionMs by mutableLongStateOf(0L)
        private set
    var durationMs by mutableLongStateOf(durationMs.coerceAtLeast(0L))
        private set
    var canSeek by mutableStateOf(true)
        private set
    var hasError by mutableStateOf(false)
        private set
    var isBuffering by mutableStateOf(false)
        private set
    // 等待缓冲或暂时失去焦点时仍能点暂停，歌词只跟随实际推进的音频时钟。
    var isPlaying by mutableStateOf(false)
        private set
    var isAdvancing by mutableStateOf(false)
        private set

    private var active = false
    private var ended = false
    private var useFfmpeg = false
    private var pendingStartMs: Long? = null
    private var player: Player? = null
    private var session: PreviewSession? = null
    private var item = MediaItem.fromUri(songFileUri)
    private val clock = LyricPlaybackClock()
    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) =
            sync(player, discontinuity = events.contains(Player.EVENT_POSITION_DISCONTINUITY))
    }

    fun onStart() {
        active = true
    }

    fun onStop() {
        active = false
        updatePosition()
        release()
    }

    var selectedGain by mutableStateOf(gain?.track)
        private set

    fun selectGain(level: PlaybackGain.Level?) {
        selectedGain = level
        session?.setGain(level?.factor ?: 1f)
    }

    fun updateMetadata(metadata: MediaMetadata) {
        if (item.mediaMetadata == metadata) return
        item = item.buildUpon().setMediaMetadata(metadata).build()
        // URI 不变，替换展示信息时保留当前媒体源及解码进度。
        player?.replaceMediaItem(0, item)
    }

    fun togglePlayback() {
        if (isPlaying) {
            isPlaying = false
            val current = player ?: return
            current.pause()
            sync(current)
        } else {
            if (ended) positionMs = clock.reset(0L)
            play()
        }
    }

    fun seekTo(positionMs: Long) {
        if (!active || !canSeek) return
        ended = false
        val limit = durationMs.takeIf { it > 0 } ?: Long.MAX_VALUE
        this.positionMs = clock.reset(positionMs.coerceIn(0L, limit))
        if (pendingStartMs != null) pendingStartMs = clock.sampleMs
        // 首次试听前只移动歌词，按下播放时再打开文件并从这个位置开始。
        player?.seekTo(clock.sampleMs)
    }

    fun playFrom(positionMs: Long) {
        if (!canSeek) return
        seekTo(positionMs)
        play()
    }

    private fun play() {
        if (!active) return
        hasError = false
        ended = false
        isPlaying = true
        player?.let {
            it.play()
            sync(it)
            return
        }
        if (session != null) return
        isBuffering = true
        val connection = createSession()
        session = connection
        try {
            if (gain != null) connection.setGain(selectedGain?.factor ?: 1f)
            connection.connect(
                onReady = { current ->
                    if (session === connection) {
                        player = current
                        current.addListener(listener)
                        load(current, isPlaying)
                    }
                },
                onDisconnected = {
                    if (session === connection) {
                        hasError = true
                        release()
                    }
                },
            )
        } catch (_: RuntimeException) {
            hasError = true
            release()
        }
    }

    private fun load(current: Player, startWhenReady: Boolean) {
        try {
            val startMs = if (canSeek) clock.sampleMs else 0L
            pendingStartMs = startMs
            checkNotNull(session).load(item, startMs, useFfmpeg)
            if (startWhenReady) current.play()
            sync(current)
        } catch (_: RuntimeException) {
            hasError = true
            release()
        }
    }

    fun updatePosition() {
        player?.let { positionMs = clock.reset(it.currentPosition) }
    }

    fun updateFrame(frameNanos: Long) {
        if (!isAdvancing) return
        val current = player ?: return
        positionMs = clock.frame(frameNanos, current.currentPosition, durationMs)
    }

    private fun sync(current: Player, discontinuity: Boolean = false) {
        if (current !== player) return
        // 更新封面、加载状态等普通事件不能打断连续的歌词时钟。
        if (discontinuity || !isAdvancing || !current.isPlaying) updatePosition()
        current.duration.takeIf { it > 0L }?.let { durationMs = it }
        val state = current.playbackState
        val ready = state == Player.STATE_READY
        val noAudio = (ready || state == Player.STATE_ENDED) &&
            !current.currentTracks.isTypeSelected(C.TRACK_TYPE_AUDIO)
        val failure = current.playerError
        // 同为 M4A，AAC 可能可直接播放，而 ALAC 可能只有轨道信息、没有可选解码器。
        // 独立 AAC 可能可以顺播，但默认的 ADTS 解析器不支持按歌词定位。
        val unseekableAac = ready && !current.isCurrentMediaItemSeekable &&
            current.currentTracks.groups.any { group ->
                group.isSelected && group.mediaTrackGroup.getFormat(0).sampleMimeType == MimeTypes.AUDIO_AAC
            }
        if (!useFfmpeg && (noAudio || unseekableAac || failure?.needsAudioDecoder() == true)) {
            val resume = current.playWhenReady
            positionMs = clock.reset(pendingStartMs ?: current.currentPosition)
            useFfmpeg = true
            canSeek = true
            load(current, startWhenReady = resume)
            return
        }
        hasError = failure != null || noAudio
        ended = state == Player.STATE_ENDED
        if (hasError || ended) {
            release()
            return
        }
        if (ready) {
            pendingStartMs = null
            canSeek = current.isCurrentMediaItemSeekable
        }
        isPlaying = current.playWhenReady
        isBuffering = state == Player.STATE_BUFFERING
        isAdvancing = current.isPlaying
    }

    private fun release() {
        positionMs = clock.reset(clock.sampleMs)
        val current = player
        val connection = session
        player = null
        session = null
        pendingStartMs = null
        current?.removeListener(listener)
        connection?.close()
        isPlaying = false
        isBuffering = false
        isAdvancing = false
    }
}

private fun PlaybackException.needsAudioDecoder(): Boolean = when (errorCode) {
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
    PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED -> true
    else -> false
}
