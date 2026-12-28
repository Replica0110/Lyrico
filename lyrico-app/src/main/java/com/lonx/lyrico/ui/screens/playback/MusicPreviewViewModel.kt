package com.lonx.lyrico.ui.screens.playback

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lonx.lyrico.data.settings.PlaybackLyricsStyle
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.song.library.SongLibraryRepository
import com.lonx.lyrico.domain.lyrics.LyricsPreviewTimeline
import com.lonx.lyrico.platform.audio.PlaybackGain
import com.lonx.lyrico.platform.player.ExternalPlayerLauncher
import com.lonx.lyrico.ui.playback.LyricsAudition
import com.lonx.lyrico.ui.playback.PreviewSong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class MusicPreviewViewModel(
    private val library: SongLibraryRepository,
    private val launcher: ExternalPlayerLauncher,
    private val settings: SettingsRepository,
) : ViewModel() {
    var song by mutableStateOf<PreviewSong?>(null)
        private set
    private var initialTimeline by mutableStateOf<LyricsPreviewTimeline?>(null)
    val timeline: LyricsPreviewTimeline?
        get() = song?.audition?.lyrics?.timeline ?: initialTimeline
    var lyricsFailed by mutableStateOf(false)
        private set
    private var opening: Job? = null

    fun play(context: Context, request: PreviewSong, onError: (String) -> Unit) {
        dismiss()
        opening = viewModelScope.launch {
            val audition = request.audition
            val open: suspend () -> Unit = open@{
                // 首帧播放前确定增益，避免先按原音量播放再突然改变。
                val gain = request.gain ?: try {
                    library.getSongByUri(request.uri)?.run {
                        PlaybackGain(replayGainTrackGain, replayGainTrackPeak, replayGainAlbumGain, replayGainAlbumPeak)
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                }
                ensureActive()
                if (audition != null && !audition.start()) return@open
                song = request.copy(gain = gain?.takeIf { it.available })
                try {
                    val raw = audition?.lyrics?.text ?: request.draftLyrics ?: library.getLyrics(request.uri).orEmpty()
                    initialTimeline = audition?.lyrics?.timeline ?: withContext(Dispatchers.Default) {
                        LyricsPreviewTimeline.parse(raw)
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    lyricsFailed = true
                }
            }
            if (audition is LyricsAudition.Candidate || audition is LyricsAudition.Editor && audition.fromSheet) {
                open()
            } else {
                launcher.launch(context, request.uri.toUri(), onBuiltIn = open, onFailure = onError)
            }
        }
    }

    fun dismiss() {
        opening?.cancel()
        opening = null
        song?.audition?.close()
        song = null
        initialTimeline = null
        lyricsFailed = false
    }

    fun saveLyricsStyle(style: PlaybackLyricsStyle, onFailure: () -> Unit) {
        viewModelScope.launch {
            try {
                settings.updateUiAppearance { it.copy(playbackLyrics = style.normalized()) }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                onFailure()
            }
        }
    }
}
