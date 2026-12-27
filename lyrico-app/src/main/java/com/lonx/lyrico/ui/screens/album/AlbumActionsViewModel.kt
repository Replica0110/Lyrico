package com.lonx.lyrico.ui.screens.album

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lonx.audiotag.model.AudioTagData
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.song.library.LibraryIndexRepository
import com.lonx.lyrico.domain.song.usecase.DeleteSongsUseCase
import com.lonx.lyrico.domain.song.usecase.SaveAudioTagsResult
import com.lonx.lyrico.domain.song.usecase.SaveAudioTagsUseCase
import com.lonx.lyrico.platform.audio.AlbumReplayGainCalculateState
import com.lonx.lyrico.platform.audio.ReplayGainScanner
import com.lonx.lyrico.ui.UiMessage
import com.lonx.lyrico.ui.audio.toUiMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch


enum class AlbumDeleteState { Idle, Deleting, Deleted }

data class AlbumActionsUiState(
    val deleteState: AlbumDeleteState = AlbumDeleteState.Idle,
    val albumName: String? = null,
    val isCalculatingAlbumReplayGain: Boolean = false,
    val showAlbumReplayGainProgressDialog: Boolean = false,
    val albumReplayGainProgress: Float? = null,
    val albumReplayGainSongCount: Int = 0,
    val albumReplayGainWrittenCount: Int = 0,
    val albumReplayGainTotalTimeMillis: Long = 0
)

class AlbumActionsViewModel(
    private val libraryIndexRepository: LibraryIndexRepository,
    private val deleteSongsUseCase: DeleteSongsUseCase,
    private val saveAudioTagsUseCase: SaveAudioTagsUseCase,
    private val replayGainScanner: ReplayGainScanner,
    private val settingsRepository: SettingsRepository,
    private val appScope: CoroutineScope,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AlbumActionsUiState())
    val uiState: StateFlow<AlbumActionsUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiMessage>()
    val events: SharedFlow<UiMessage> = _events.asSharedFlow()

    private var replayGainJob: Job? = null
    private var replayGainStartedAt: Long = 0L

    fun shareAlbum(context: Context, albumId: Long) {
        viewModelScope.launch {
            shareAlbum(context, libraryIndexRepository.getSongsByAlbumId(albumId))
        }
    }

    fun shareAlbum(context: Context, songs: List<SongListRow>) {
        if (songs.isEmpty()) return

        val uris = songs.map { it.uri.toUri() }.toCollection(ArrayList())
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "audio/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(
            Intent.createChooser(
                intent,
                context.getString(R.string.share_chooser_title)
            )
        )
    }

    fun deleteAlbum(albumId: Long) {
        deleteAlbum { libraryIndexRepository.getSongsByAlbumId(albumId) }
    }

    fun deleteAlbum(songs: List<SongListRow>) {
        if (_uiState.value.deleteState == AlbumDeleteState.Deleting) return
        deleteAlbum { songs }
    }

    private fun deleteAlbum(loadSongs: suspend () -> List<SongListRow>) {
        _uiState.update { it.copy(deleteState = AlbumDeleteState.Deleting) }
        viewModelScope.launch {
            // 用户确认后，即使手动返回，也要将文件删除和曲库索引更新一起完成。
            val result = try {
                appScope.async { deleteSongsUseCase(loadSongs()) }.await()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update { it.copy(deleteState = AlbumDeleteState.Idle) }
                _events.emit(UiMessage.StringResource(R.string.unknown_error, error.message ?: error.javaClass.simpleName))
                return@launch
            }
            _events.emit(UiMessage.StringResource(R.string.album_delete_success, result.deleted, result.total))
            val deleted = result.total > 0 && result.deleted == result.total
            _uiState.update {
                it.copy(deleteState = if (deleted) AlbumDeleteState.Deleted else AlbumDeleteState.Idle)
            }
        }
    }

    fun calculateAlbumReplayGain(albumId: Long) {
        viewModelScope.launch {
            calculateAlbumReplayGain(libraryIndexRepository.getSongsByAlbumId(albumId))
        }
    }

    fun calculateAlbumReplayGain(songs: List<SongListRow>) {
        if (_uiState.value.isCalculatingAlbumReplayGain) return
        if (songs.isEmpty()) {
            viewModelScope.launch {
                _events.emit(UiMessage.StringResource(R.string.replay_gain_no_songs))
            }
            return
        }

        replayGainJob?.cancel()
        replayGainJob = viewModelScope.launch(Dispatchers.IO) {
            replayGainStartedAt = System.currentTimeMillis()
            _uiState.update {
                it.copy(
                    isCalculatingAlbumReplayGain = true,
                    showAlbumReplayGainProgressDialog = true,
                    albumReplayGainProgress = 0f,
                    albumReplayGainSongCount = songs.size,
                    albumReplayGainWrittenCount = 0,
                    albumReplayGainTotalTimeMillis = 0L,
                    albumName = songs.firstOrNull()?.album
                )
            }

            try {
                val replayGainSettings = settingsRepository.getReplayGainSettings()
                replayGainScanner.analyzeAlbum(
                    songs.map { it.uri },
                    replayGainSettings.peakMode
                ).collect { state ->
                    when (state) {
                        is AlbumReplayGainCalculateState.Progress -> {
                            _uiState.update {
                                it.copy(albumReplayGainProgress = (state.percent * ANALYZE_PROGRESS_WEIGHT).coerceIn(0f, ANALYZE_PROGRESS_WEIGHT))
                            }
                        }
                        AlbumReplayGainCalculateState.Cancelled -> {
                            _events.emit(UiMessage.StringResource(R.string.replay_gain_calculate_cancelled))
                        }
                        is AlbumReplayGainCalculateState.Failed -> {
                            _events.emit(state.error.toUiMessage())
                        }
                        is AlbumReplayGainCalculateState.Success -> {
                            writeAlbumReplayGain(songs, state, replayGainSettings.targetLoudness)
                        }
                    }
                }
            } finally {
                val duration = if (replayGainStartedAt > 0L) {
                    System.currentTimeMillis() - replayGainStartedAt
                } else {
                    0L
                }
                _uiState.update {
                    it.copy(
                        isCalculatingAlbumReplayGain = false,
                        albumReplayGainProgress = it.albumReplayGainProgress ?: 0f,
                        albumReplayGainTotalTimeMillis = duration
                    )
                }
            }
        }
    }

    fun cancelAlbumReplayGain() {
        replayGainJob?.cancel()
        _uiState.update {
            it.copy(
                isCalculatingAlbumReplayGain = false,
                albumReplayGainProgress = 0f
            )
        }
        viewModelScope.launch {
            _events.emit(UiMessage.StringResource(R.string.replay_gain_calculate_cancelled))
        }
    }

    fun closeAlbumReplayGainProgressDialog() {
        if (_uiState.value.isCalculatingAlbumReplayGain) return
        _uiState.update { it.copy(showAlbumReplayGainProgressDialog = false) }
    }

    fun clearAlbumReplayGainProgressDialog() {
        if (_uiState.value.isCalculatingAlbumReplayGain || _uiState.value.showAlbumReplayGainProgressDialog) return
        _uiState.update {
            it.copy(
                albumReplayGainProgress = null,
                albumReplayGainSongCount = 0,
                albumReplayGainWrittenCount = 0,
                albumReplayGainTotalTimeMillis = 0L
            )
        }
    }

    private suspend fun writeAlbumReplayGain(
        songs: List<SongListRow>,
        state: AlbumReplayGainCalculateState.Success,
        targetLoudness: Double
    ) {
        val tagData = AudioTagData(
            replayGainAlbumGain = replayGainScanner.formatGain(state.analysis.loudnessLufs, targetLoudness),
            replayGainAlbumPeak = replayGainScanner.formatPeak(state.analysis.peak),
            replayGainReferenceLoudness = replayGainScanner.formatReferenceLoudness(targetLoudness)
        )

        var written = 0
        for (song in songs) {
            when (val result = saveAudioTagsUseCase.patch(song.uri, tagData)) {
                is SaveAudioTagsResult.Success -> {
                    written += 1
                    val writeProgress = if (songs.isNotEmpty()) {
                        WRITE_PROGRESS_WEIGHT * written.toFloat() / songs.size.toFloat()
                    } else {
                        WRITE_PROGRESS_WEIGHT
                    }
                    _uiState.update {
                        it.copy(
                            albumReplayGainWrittenCount = written,
                            albumReplayGainProgress = (ANALYZE_PROGRESS_WEIGHT + writeProgress).coerceIn(0f, 1f)
                        )
                    }
                }
                is SaveAudioTagsResult.PermissionRequired -> {
                    _events.emit(UiMessage.StringResource(R.string.album_replay_gain_write_permission_required))
                    return
                }
                is SaveAudioTagsResult.Failed -> {
                    _events.emit(
                        UiMessage.StringResource(
                            R.string.album_replay_gain_write_failed,
                            result.error.message ?: result.error::class.java.simpleName
                        )
                    )
                    return
                }
            }
        }

        _events.emit(
            UiMessage.StringResource(
                R.string.album_replay_gain_success,
                written
            )
        )
    }

    private companion object {
        const val ANALYZE_PROGRESS_WEIGHT = 0.9f
        const val WRITE_PROGRESS_WEIGHT = 0.1f
    }
}
