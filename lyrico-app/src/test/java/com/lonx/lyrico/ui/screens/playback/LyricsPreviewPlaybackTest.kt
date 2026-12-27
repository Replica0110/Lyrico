package com.lonx.lyrico.ui.screens.playback

import android.app.Application
import androidx.media3.common.C
import androidx.media3.common.FlagSet
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackGroup
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import com.lonx.lyrico.platform.audio.PreviewSession
import com.lonx.lyrico.platform.audio.previewPlayerCommands
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.lang.reflect.Proxy

@UnstableApi
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, manifest = Config.NONE)
class LyricsPreviewPlaybackTest {
    private val uri = "content://media/external/audio/media/135"
    private val players = mutableListOf<TestPlayer>()
    private val playback = LyricsPreviewPlayback(uri, 30_000L) {
        TestPlayer().also(players::add)
    }.apply { onStart() }

    @Test
    fun scrubBeforePlayDefersOpeningAndFollowsTheAudioClockAfterBuffering() {
        playback.seekTo(7_200)
        assertEquals(7_200L, playback.positionMs)
        assertTrue(players.isEmpty())

        playback.togglePlayback()
        val audio = players.single()
        assertFalse(audio.ffmpeg)
        assertEquals(uri, audio.item.localConfiguration?.uri.toString())
        assertEquals(7_200L, audio.position)
        assertEquals(30_000L, playback.durationMs)
        assertTrue(playback.isPlaying)
        assertTrue(playback.isBuffering)
        assertFalse(playback.isAdvancing)

        playback.seekTo(9_000)
        assertEquals(9_000L, audio.position)
        audio.duration = 25_000L
        audio.dispatch(Player.STATE_READY)
        assertTrue(playback.isAdvancing)
        assertFalse(playback.isBuffering)
        assertEquals(25_000L, playback.durationMs)
        audio.position = 9_130L
        playback.updatePosition()
        assertEquals(9_130L, playback.positionMs)

        playback.togglePlayback()
        assertFalse(playback.isPlaying)
        playback.seekTo(32_000)
        assertEquals(25_000L, audio.position)
        assertFalse(audio.playWhenReady)
        playback.playFrom(-100)
        assertEquals(0L, audio.position)
        assertTrue(audio.playWhenReady)
    }

    @Test
    fun onlyContinuousPlaybackProjectsFramesAndSeeksImmediatelyReanchor() {
        playback.playFrom(2_000L)
        val audio = players.single()
        audio.dispatch(Player.STATE_READY)
        playback.updateFrame(0L)
        playback.updateFrame(64_000_000L)
        audio.dispatch(Player.STATE_READY)
        assertEquals(2_064L, playback.positionMs)

        // 系统媒体控件的短距离跳转也必须立即采用真实位置。
        audio.position = 2_030L
        audio.dispatch(Player.STATE_READY, discontinuity = true)
        assertEquals(2_030L, playback.positionMs)
        playback.updateFrame(80_000_000L)
        playback.updateFrame(96_000_000L)
        assertEquals(2_046L, playback.positionMs)
        playback.seekTo(1_980L)
        playback.updateFrame(112_000_000L)
        assertEquals(1_980L, playback.positionMs)
        assertEquals(1_980L, audio.position)
        playback.updateFrame(144_000_000L)
        playback.togglePlayback()
        playback.updateFrame(160_000_000L)
        assertEquals(1_980L, playback.positionMs)

        playback.togglePlayback()
        playback.updateFrame(176_000_000L)
        playback.updateFrame(192_000_000L)
        audio.dispatch(Player.STATE_BUFFERING)
        playback.updateFrame(208_000_000L)
        assertEquals(1_980L, playback.positionMs)
        audio.dispatch(Player.STATE_READY)
        // 回到前台时刷新采样，后台经过的时间不能累加到播放器的读数上。
        audio.position = 15_000L
        playback.updatePosition()
        playback.updateFrame(13_000_000_000L)
        assertEquals(15_000L, playback.positionMs)
    }

    @Test
    fun fallbackAndRetryNeverStartFromAnExtrapolatedPosition() {
        playback.playFrom(3_000L)
        val audio = players.single()
        audio.dispatch(Player.STATE_READY)
        playback.updateFrame(0L)
        playback.updateFrame(100_000_000L)
        assertEquals(3_100L, playback.positionMs)
        audio.position = 3_080L
        audio.failure = PlaybackException("Decoder failed", null, PlaybackException.ERROR_CODE_DECODING_FAILED)
        audio.dispatch(Player.STATE_IDLE)
        assertTrue(audio.ffmpeg)
        assertEquals(3_080L, audio.position)
        audio.dispatch(Player.STATE_READY)
        playback.updateFrame(200_000_000L)
        playback.updateFrame(300_000_000L)
        assertEquals(3_180L, playback.positionMs)
        audio.disconnectNow()
        playback.togglePlayback()
        assertEquals(3_080L, players.last().position)
    }

    @Test
    fun readErrorStopsTheClockAndRetryOpensTheSameUriAtTheSavedPosition() {
        playback.playFrom(2_000)
        val first = players.single()
        first.dispatch(Player.STATE_READY)
        first.position = 2_750L
        first.failure = PlaybackException("Read failed", null, PlaybackException.ERROR_CODE_IO_UNSPECIFIED)
        first.dispatch(Player.STATE_IDLE)
        assertTrue(first.released)
        assertEquals(1, players.size)
        assertTrue(playback.hasError)
        assertFalse(playback.isAdvancing)
        playback.togglePlayback()
        val second = players.last()
        assertFalse(second.ffmpeg)
        assertFalse(playback.hasError)
        assertEquals(2_750L, second.position)
        assertEquals(first.item, second.item)
    }

    @Test
    fun explicitCloseReleasesAndEndReplaysFromZero() {
        playback.playFrom(3_500)
        val first = players.single()
        assertEquals(3_500L, first.position)
        first.position = 4_000L
        playback.onStop()
        assertTrue(first.released)
        assertFalse(playback.isPlaying)
        playback.playFrom(7_000)
        playback.onStart()
        assertEquals(1, players.size)
        playback.togglePlayback()
        val second = players.last()
        assertEquals(4_000L, second.position)
        second.position = 30_000L
        second.dispatch(Player.STATE_ENDED)
        assertTrue(second.released)
        assertFalse(playback.isPlaying)
        assertFalse(playback.hasError)
        playback.togglePlayback()
        assertEquals(0L, players.last().position)
    }

    @Test
    fun retainedPreviewDoesNotAutoPlayTwiceAndLateArtworkKeepsItsPosition() {
        val holder = PreviewPlaybackViewModel()
        holder.open(playback)
        val audio = players.single()
        audio.dispatch(Player.STATE_READY)
        audio.position = 4_100L
        playback.togglePlayback()
        holder.open(playback)
        assertFalse(audio.playWhenReady)
        val metadata = MediaMetadata.Builder().setTitle("Preview").setArtist("Artist")
            .setArtworkData(byteArrayOf(1, 2), MediaMetadata.PICTURE_TYPE_FRONT_COVER).build()
        playback.updateMetadata(metadata)
        assertEquals(metadata, audio.item.mediaMetadata)
        assertEquals(4_100L, audio.position)
        assertEquals(1, audio.loadCount)
        audio.playWhenReady = true
        audio.dispatch(Player.STATE_READY)
        assertTrue(playback.isPlaying)
        val other = LyricsPreviewPlayback("content://media/second", 4_000L) { TestPlayer().also(players::add) }
        holder.open(other)
        assertTrue(audio.released)
        assertEquals(2, players.size)
        holder.close()
        assertTrue(players.last().released)
    }

    @Test
    fun closeOrPauseWhileBindingCannotStartUnexpectedAudio() {
        val deferred = TestPlayer(defer = true)
        val preview = LyricsPreviewPlayback(uri, 12_000L) { deferred }
        preview.onStart()
        preview.playFrom(1_200L)
        assertTrue(preview.isBuffering)
        preview.togglePlayback()
        preview.seekTo(3_000L)
        deferred.connectNow()
        assertFalse(deferred.playWhenReady)
        assertEquals(3_000L, deferred.position)
        deferred.disconnectNow()
        assertFalse(preview.isPlaying)
        assertTrue(deferred.released)

        val late = TestPlayer(defer = true)
        val closing = LyricsPreviewPlayback(uri, 12_000L) { late }
        closing.onStart()
        closing.togglePlayback()
        closing.onStop()
        late.connectNow()
        assertEquals(0, late.loadCount)
        assertFalse(late.playWhenReady)
        assertTrue(late.released)
    }

    @Test
    fun systemMediaControlsCannotReplaceTheUriOrManipulateAQueue() {
        assertTrue(previewPlayerCommands.contains(Player.COMMAND_PLAY_PAUSE))
        assertTrue(previewPlayerCommands.contains(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM))
        assertFalse(previewPlayerCommands.contains(Player.COMMAND_SET_MEDIA_ITEM))
        assertFalse(previewPlayerCommands.contains(Player.COMMAND_CHANGE_MEDIA_ITEMS))
        assertFalse(previewPlayerCommands.contains(Player.COMMAND_SEEK_TO_NEXT))
        assertFalse(previewPlayerCommands.contains(Player.COMMAND_SEEK_TO_PREVIOUS))
        assertFalse(previewPlayerCommands.contains(Player.COMMAND_SET_SHUFFLE_MODE))
        assertFalse(previewPlayerCommands.contains(Player.COMMAND_SET_REPEAT_MODE))
    }

    @Test
    fun unsupportedContainerOpensFfmpegAtTheRequestedLyricAndKeepsItForReplay() {
        playback.playFrom(12_345)
        val first = players.single()
        first.failure = PlaybackException("Unknown container", null, PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED)
        first.dispatch(Player.STATE_IDLE)
        assertFalse(first.released)
        assertFalse(playback.hasError)
        val second = players.single()
        assertTrue(second.ffmpeg)
        assertEquals(2, second.loadCount)
        assertEquals(12_345L, second.position)
        second.dispatch(Player.STATE_READY)
        assertTrue(playback.isAdvancing)
        second.dispatch(Player.STATE_ENDED)
        playback.togglePlayback()
        assertTrue(players.last().ffmpeg)
        assertEquals(0L, players.last().position)
    }

    @Test
    fun decoderFailureDuringPauseKeepsClockPausedAtLastPosition() {
        playback.togglePlayback()
        val first = players.single()
        first.dispatch(Player.STATE_READY)
        first.position = 5_100
        playback.togglePlayback()
        first.failure = PlaybackException("Unsupported codec", null, PlaybackException.ERROR_CODE_DECODING_FAILED)
        first.dispatch(Player.STATE_IDLE)
        val second = players.last()
        assertTrue(second.ffmpeg)
        assertFalse(second.playWhenReady)
        assertEquals(5_100L, second.position)
        second.dispatch(Player.STATE_READY)
        assertFalse(playback.isAdvancing)
    }

    @Test
    fun unseekableAacRestoresTheRequestedPositionEvenWhenThePlatformResetsIt() {
        playback.playFrom(9_000)
        val first = players.single()
        first.seekable = false
        first.position = 0L
        first.dispatch(Player.STATE_READY)
        val second = players.last()
        assertTrue(second.ffmpeg)
        assertEquals(9_000L, second.position)
        second.dispatch(Player.STATE_READY)
        playback.seekTo(13_000L)
        assertEquals(13_000L, second.position)
    }

    @Test
    fun missingAudioFallsBackOnlyOnceAndManualRetryHonorsSeekSupport() {
        playback.togglePlayback()
        val first = players.single()
        first.tracks = Tracks.EMPTY
        first.dispatch(Player.STATE_READY)
        assertFalse(first.released)
        assertFalse(playback.hasError)
        val fallback = players.single()
        assertTrue(fallback.ffmpeg)
        fallback.tracks = Tracks.EMPTY
        fallback.dispatch(Player.STATE_READY)
        assertTrue(playback.hasError)
        assertTrue(fallback.released)
        assertEquals(2, first.loadCount)
        playback.togglePlayback()
        assertFalse(playback.hasError)
        val second = players.last()
        assertTrue(second.ffmpeg)
        second.seekable = false
        second.dispatch(Player.STATE_READY)
        assertFalse(playback.canSeek)
        playback.playFrom(7_000)
        playback.seekTo(9_000)
        assertEquals(0L, second.position)
    }

    private class TestPlayer(private val defer: Boolean = false) : PreviewSession {
        var ffmpeg = false
        var loadCount = 0
        private lateinit var connected: (Player) -> Unit
        private lateinit var disconnected: () -> Unit

        override fun connect(onReady: (Player) -> Unit, onDisconnected: () -> Unit) {
            connected = onReady
            disconnected = onDisconnected
            if (!defer) connectNow()
        }

        fun connectNow() = connected(player)
        fun disconnectNow() = disconnected()

        override fun load(item: MediaItem, positionMs: Long, useFfmpeg: Boolean) {
            loadCount++
            ffmpeg = useFfmpeg
            failure = null
            seekable = true
            player.setMediaItem(item, positionMs)
            player.prepare()
        }

        override fun close() = player.release()

        lateinit var item: MediaItem
        var position = 0L
        var duration = C.TIME_UNSET
        var playWhenReady = false
        var released = false
        var seekable = true
        var failure: PlaybackException? = null
        var tracks = Tracks(
            listOf(
                Tracks.Group(
                    TrackGroup(Format.Builder().setSampleMimeType(MimeTypes.AUDIO_AAC).build()),
                    false, intArrayOf(C.FORMAT_HANDLED), booleanArrayOf(true),
                ),
            ),
        )
        private var state = Player.STATE_IDLE
        private var listener: Player.Listener? = null
        val player = Proxy.newProxyInstance(
            Player::class.java.classLoader, arrayOf(Player::class.java),
        ) { _, method, arguments ->
            val args = arguments.orEmpty()
            when (method.name) {
                "addListener" -> listener = args[0] as Player.Listener
                "removeListener" -> listener = null
                "setMediaItem" -> {
                    item = args[0] as MediaItem
                    position = args[1] as Long
                }
                "replaceMediaItem" -> item = args[1] as MediaItem
                "prepare" -> state = Player.STATE_BUFFERING
                "play" -> playWhenReady = true
                "pause" -> playWhenReady = false
                "seekTo" -> position = args[0] as Long
                "release" -> released = true
                "getCurrentTracks" -> return@newProxyInstance tracks
                "getDuration" -> return@newProxyInstance duration
                "getCurrentPosition" -> return@newProxyInstance position
                "getPlaybackState" -> return@newProxyInstance state
                "getPlayWhenReady" -> return@newProxyInstance playWhenReady
                "getPlayerError" -> return@newProxyInstance failure
                "isCurrentMediaItemSeekable" -> return@newProxyInstance seekable
                "isPlaying" -> return@newProxyInstance state == Player.STATE_READY && playWhenReady
                else -> error(method.name)
            }
            null
        } as Player

        fun dispatch(newState: Int, discontinuity: Boolean = false) {
            state = newState
            val events = FlagSet.Builder()
            if (discontinuity) events.add(Player.EVENT_POSITION_DISCONTINUITY)
            checkNotNull(listener).onEvents(player, Player.Events(events.build()))
        }
    }
}
