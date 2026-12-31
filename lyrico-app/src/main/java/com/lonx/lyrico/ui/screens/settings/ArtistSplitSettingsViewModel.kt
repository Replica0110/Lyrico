package com.lonx.lyrico.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lonx.lyrico.data.settings.ArtistSplitConfig
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.song.library.LibraryIndexRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ArtistSplitSettingsUiState(
    val config: ArtistSplitConfig = ArtistSplitConfig(),
    val isRebuildingIndex: Boolean = false,
    val hasPendingIndexRebuild: Boolean = false,
    val rebuildFailed: Boolean = false,
    val rebuildCompleted: Boolean = false,
    val initialized: Boolean = false,
)

class ArtistSplitSettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val libraryIndexRepository: LibraryIndexRepository
) : ViewModel() {
    private val isRebuildingIndex = MutableStateFlow(false)
    private val rebuildFailed = MutableStateFlow(false)
    private val rebuildCompleted = MutableStateFlow(false)

    val uiState: StateFlow<ArtistSplitSettingsUiState> =
        combine(
            settingsRepository.artistSplitConfigFlow,
            settingsRepository.artistIndexRebuildPending,
            isRebuildingIndex,
            rebuildFailed,
            rebuildCompleted
        ) { config, pending, rebuilding, failed, completed ->
            ArtistSplitSettingsUiState(
                config = config,
                hasPendingIndexRebuild = pending,
                isRebuildingIndex = rebuilding,
                rebuildFailed = failed,
                rebuildCompleted = completed,
                initialized = true,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ArtistSplitSettingsUiState()
        )

    fun clearRebuildFailed() {
        rebuildFailed.value = false
    }

    fun clearRebuildCompleted() {
        rebuildCompleted.value = false
    }

    fun setEnabled(enabled: Boolean) {
        updateConfig { it.copy(enabled = enabled) }
    }

    internal fun updateSeparators(change: RuleChange) {
        updateConfig { it.copy(separators = change.applyTo(it.separators)) }
    }

    internal fun updateNoSplitArtists(change: RuleChange) {
        updateConfig { it.copy(noSplitArtists = change.applyTo(it.noSplitArtists)) }
    }

    fun rebuildArtistIndex() {
        if (isRebuildingIndex.value) return
        viewModelScope.launch {
            isRebuildingIndex.value = true
            rebuildCompleted.value = false
            try {
                libraryIndexRepository.rebuildArtistIndex()
                rebuildCompleted.value = !settingsRepository.artistIndexRebuildPending.first()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                rebuildFailed.value = true
            } finally {
                isRebuildingIndex.value = false
            }
        }
    }

    private fun updateConfig(transform: (ArtistSplitConfig) -> ArtistSplitConfig) {
        viewModelScope.launch {
            settingsRepository.updateArtistSplitConfig(transform)
            rebuildCompleted.value = false
        }
    }
}
