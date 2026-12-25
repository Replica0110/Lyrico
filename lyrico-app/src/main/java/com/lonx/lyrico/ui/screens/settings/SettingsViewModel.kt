package com.lonx.lyrico.ui.screens.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lonx.lyrico.R
import com.lonx.lyrico.data.cache.CacheCategory
import com.lonx.lyrico.data.cache.CacheManager
import com.lonx.lyrico.data.log.AppLogLevel
import com.lonx.lyrico.data.log.AppLogRepository
import com.lonx.lyrico.data.log.AppLogType
import com.lonx.lyrico.data.log.recordOperation
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.LyricsLineTrack
import com.lonx.lyrico.data.lyrics.LyricsProcessingOptions
import com.lonx.lyrico.data.lyrics.LyricsRenderConfig
import com.lonx.lyrico.data.plugin.PluginMetadataFieldWriteRule
import com.lonx.lyrico.data.settings.ArtistSeparator
import com.lonx.lyrico.data.settings.NetworkSettings
import com.lonx.lyrico.data.settings.ReplayGainPeakMode
import com.lonx.lyrico.data.settings.ReplayGainSettings
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.settings.ThemeColor
import com.lonx.lyrico.data.settings.ThemeMode
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import com.lonx.lyrico.data.settings.toArtistSeparator
import com.lonx.lyrico.data.song.search.SearchSourceTabStyle
import com.lonx.lyrico.data.text.ConversionMode
import com.lonx.lyrico.platform.player.AudioPlayerApps
import com.lonx.lyrico.platform.storage.AllFilesAccess
import com.lonx.lyrico.platform.storage.DownloadsFileWriter
import com.lonx.lyrico.ui.UiMessage
import com.lonx.lyrico.ui.update.UpdatePromptCoordinator
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


data class SettingsUiState(
    val networkSettings: NetworkSettings = NetworkSettings(),
    val checkUpdateEnabled: Boolean = true,
    val isInitialized: Boolean = false,
    val defaultPlayerComponent: String? = null,
    val defaultPlayerLabel: String? = null,
    val artistPosterFolder: String? = null,
    val lyricFormat: LyricsFormat = LyricsFormat.VERBATIM_LRC,
    val separator: ArtistSeparator = ArtistSeparator.SLASH,
    val romaEnabled: Boolean = false,
    val lyricLineOrder: List<LyricsLineTrack> = com.lonx.lyrico.data.lyrics.defaultLyricsLineOrder,
    val translationEnabled: Boolean = false,
    val lyricIndexEnabled: Boolean = false,
    val ignoreShortAudio: Boolean = false,
    val searchSourceOrder: List<String> = emptyList(),
    val enabledSearchSources: Set<String> = emptySet(),
    val searchPageSize: Int = 20,
    val searchSourceTabStyle: SearchSourceTabStyle = SearchSourceTabStyle.ICON_AND_TEXT,
    val showAllSearchResultFields: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val monetEnable: Boolean = false,
    val uiAppearance: UiAppearanceSettings = UiAppearanceSettings(),
    val keyColor: ThemeColor = ThemeColor.BLUE,
    val onlyTranslationIfAvailable: Boolean = false,
    val removeEmptyLines: Boolean = true,
    val categorizedCacheSize: Map<CacheCategory, Long> = emptyMap(),
    val totalCacheSize: Long = 0L,
    val conversionMode: ConversionMode = ConversionMode.NONE,
    val lyricsTagLineKeywords: List<String> = emptyList(),
    val metadataFieldWriteRules: List<PluginMetadataFieldWriteRule> = emptyList(),
    val replayGainTargetLoudness: Double = -18.0,
    val replayGainPeakMode: ReplayGainPeakMode = ReplayGainPeakMode.SAMPLE_PEAK
) {
    /**
     * 返回按优先级排序且启用的搜索源列表
     */
    val filteredSearchSources: List<String>
        get() = searchSourceOrder.filter { it in enabledSearchSources }
}
sealed class SettingsEvent {
    data class ShowToast(val message: UiMessage) : SettingsEvent()
}
class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val appLogRepository: AppLogRepository,
    private val applicationContext: Context,
    private val cacheManager: CacheManager,
    private val updatePromptCoordinator: UpdatePromptCoordinator,
) : ViewModel() {
    val proActivated = settingsRepository.proActivated
    val updateState = updatePromptCoordinator.state
    val updateEffect = updatePromptCoordinator.effect

    private var networkSave: Deferred<Boolean>? = null

    fun checkUpdate() = updatePromptCoordinator.checkForUpdate(networkSave)

    private val _allFilesAccessGranted = MutableStateFlow(AllFilesAccess.isGranted())
    val allFilesAccessGranted: StateFlow<Boolean> = _allFilesAccessGranted.asStateFlow()

    fun refreshAllFilesAccess() {
        _allFilesAccessGranted.value = AllFilesAccess.isGranted()
    }

    fun openAllFilesAccessSettings() {
        if (!AllFilesAccess.openSettings(applicationContext)) {
            viewModelScope.launch {
                _events.emit(SettingsEvent.ShowToast(
                    UiMessage.StringResource(R.string.all_files_access_settings_unavailable)
                ))
            }
        }
    }

    private val categorizedCacheSize = cacheManager.categorizedCacheSize
    private var cacheRefreshJob: kotlinx.coroutines.Job? = null
    private var cachePageJob: kotlinx.coroutines.Job? = null
    private val _cacheBusy = MutableStateFlow(false)
    val cacheBusy = _cacheBusy.asStateFlow()
    private val defaultPlayerRefresh = MutableStateFlow(0L)
    private data class DefaultPlayerState(val component: String?, val label: String?)
    private val defaultPlayerState = combine(
        settingsRepository.defaultPlayerComponent, defaultPlayerRefresh
    ) { component, _ -> component }.map { component ->
        val label = component?.let { withContext(Dispatchers.IO) { AudioPlayerApps.label(applicationContext, it) } }
        DefaultPlayerState(component, label)
    }

    fun refreshDefaultPlayerInfo() {
        defaultPlayerRefresh.value++
    }

    fun setDefaultPlayerComponent(component: String?) {
        viewModelScope.launch {
            try {
                settingsRepository.saveDefaultPlayerComponent(component)
            } catch (error: kotlinx.coroutines.CancellationException) {
                throw error
            } catch (error: Exception) {
                _events.emit(SettingsEvent.ShowToast(
                    UiMessage.StringResource(R.string.unknown_error, error.message.orEmpty())
                ))
            }
        }
    }

    private data class SettingsBaseState(
        val lyric: LyricsRenderConfig,
        val search: com.lonx.lyrico.data.song.search.SearchConfig,
        val theme: com.lonx.lyrico.data.settings.ThemeConfig,
        val ignoreShortAudio: Boolean,
        val lyricsTagLineKeywords: List<String>,
        val metadataFieldRules: List<PluginMetadataFieldWriteRule>,
        val replayGainTargetLoudness: Double,
        val replayGainPeakMode: ReplayGainPeakMode,
        val uiAppearance: UiAppearanceSettings,
    )

    private data class SettingsTailState(
        val ignoreShortAudio: Boolean,
        val lyricsTagLineKeywords: List<String>,
        val metadataFieldRules: List<PluginMetadataFieldWriteRule>,
        val replayGain: ReplayGainSettings,
        val visual: UiAppearanceSettings
    )

    private val settingsTailState = combine(
        settingsRepository.ignoreShortAudio,
        settingsRepository.lyricsTagLineKeywords,
        settingsRepository.metadataFieldWriteRules,
        settingsRepository.replayGainSettings,
        settingsRepository.uiAppearance,
    ) { ignoreShort, lyricsTagLineKeywords, metadataFieldRules, replayGain, visual ->
        SettingsTailState(ignoreShort, lyricsTagLineKeywords, metadataFieldRules, replayGain, visual)
    }

    private val settingsBaseState = combine(
        settingsRepository.lyricRenderConfigFlow,
        settingsRepository.searchConfigFlow,
        settingsRepository.themeConfigFlow,
        settingsTailState
    ) { lyric, search, theme, tail ->
        SettingsBaseState(
            lyric,
            search,
            theme,
            tail.ignoreShortAudio,
            tail.lyricsTagLineKeywords,
            tail.metadataFieldRules,
            tail.replayGain.targetLoudness,
            tail.replayGain.peakMode,
            tail.visual,
        )
    }

    private val baseUiState = combine(
        settingsBaseState,
        categorizedCacheSize,
        settingsRepository.lyricIndexEnabled,
        defaultPlayerState,
        settingsRepository.artistPosterFolder,
    ) { base, cacheMap, lyricIndexEnabled, defaultPlayer, artistPosterFolder ->
        SettingsUiState(
            isInitialized = true,
            defaultPlayerComponent = defaultPlayer.component,
            defaultPlayerLabel = defaultPlayer.label,
            artistPosterFolder = artistPosterFolder,
            lyricFormat = base.lyric.format,
            romaEnabled = base.lyric.showRomanization,
            lyricLineOrder = base.lyric.normalizedLineOrder,
            translationEnabled = base.lyric.showTranslation,
            separator = base.search.separator.toArtistSeparator(),
            searchSourceOrder = base.search.searchSourceOrder,
            enabledSearchSources = base.search.enabledSearchSources,
            searchPageSize = base.search.searchPageSize,
            searchSourceTabStyle = base.search.searchSourceTabStyle,
            showAllSearchResultFields = base.search.showAllSearchResultFields,
            themeMode = base.theme.themeMode,
            lyricIndexEnabled = lyricIndexEnabled,
            ignoreShortAudio = base.ignoreShortAudio,
            monetEnable = base.theme.monetEnable,
            uiAppearance = base.uiAppearance,
            keyColor = base.theme.keyColor,
            categorizedCacheSize = cacheMap,
            onlyTranslationIfAvailable = base.lyric.onlyTranslationIfAvailable,
            totalCacheSize = cacheMap.values.sum(),
            removeEmptyLines = base.lyric.removeEmptyLines,
            conversionMode = base.lyric.conversionMode,
            lyricsTagLineKeywords = base.lyricsTagLineKeywords,
            metadataFieldWriteRules = base.metadataFieldRules,
            replayGainTargetLoudness = base.replayGainTargetLoudness,
            replayGainPeakMode = base.replayGainPeakMode
        )
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        baseUiState,
        settingsRepository.networkSettings.filterNotNull(),
        settingsRepository.checkUpdateEnabled,
    ) { state, network, checkUpdates ->
        state.copy(networkSettings = network, checkUpdateEnabled = checkUpdates)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState(
            categorizedCacheSize = categorizedCacheSize.value,
            totalCacheSize = categorizedCacheSize.value.values.sum(),
        )
    )
    private val _events = MutableSharedFlow<SettingsEvent>()
    val events = _events.asSharedFlow()
    fun setLyricFormat(mode: LyricsFormat) {
        viewModelScope.launch {
            settingsRepository.saveLyricDisplayMode(mode)
        }
    }
    fun prepareCache(onReady: () -> Unit) {
        if (cachePageJob?.isActive == true) return
        cachePageJob = viewModelScope.launch {
            try {
                if (categorizedCacheSize.value.isEmpty()) {
                    cacheRefreshJob?.join()
                    if (categorizedCacheSize.value.isEmpty()) cacheManager.getCategorizedCacheSize()
                }
                onReady()
            } catch (error: Exception) {
                reportCacheFailure(error)
            }
        }
    }

    fun refreshCache() {
        if (_cacheBusy.value || cacheRefreshJob?.isActive == true) return
        cacheRefreshJob = viewModelScope.launch {
            try {
                cacheManager.getCategorizedCacheSize()
            } catch (error: Exception) {
                reportCacheFailure(error)
            }
        }
    }
    fun clearCache(categories: Set<CacheCategory>) {
        val selected = categories.toSet()
        if (_cacheBusy.value || selected.isEmpty()) return
        _cacheBusy.value = true
        viewModelScope.launch {
            try {
                cacheManager.clearCache(selected)
                _events.emit(SettingsEvent.ShowToast(UiMessage.StringResource(R.string.storage_cache_cleared)))
            } catch (error: Exception) {
                // A partially completed cleanup must not leave the chart showing the old sizes.
                if (error !is kotlinx.coroutines.CancellationException) {
                    runCatching { cacheManager.getCategorizedCacheSize() }
                }
                reportCacheFailure(error)
            } finally {
                _cacheBusy.value = false
            }
        }
    }

    private suspend fun reportCacheFailure(error: Exception) {
        if (error is kotlinx.coroutines.CancellationException) throw error
        appLogRepository.recordOperation(AppLogType.APP, TAG, "Cache operation failed",
            error.stackTraceToString(), level = AppLogLevel.ERROR)
        _events.emit(SettingsEvent.ShowToast(UiMessage.StringResource(
            R.string.cache_operation_failed, error.message ?: error::class.java.simpleName
        )))
    }

    fun setLyricLineOrder(order: List<LyricsLineTrack>) {
        viewModelScope.launch { settingsRepository.saveLyricLineOrder(order) }
    }

    fun setRomaEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.saveRomaEnabled(enabled)
        }
    }

    fun setTranslationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.saveTranslationEnabled(enabled)
        }
    }
    fun setOnlyTranslationIfAvailable(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.saveOnlyTranslationIfAvailable(enabled)
        }
    }
    fun setMonetEnable(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.saveMonetEnable(enabled)
        }
    }

    fun updateUiAppearance(transform: (UiAppearanceSettings) -> UiAppearanceSettings) {
        viewModelScope.launch { settingsRepository.updateUiAppearance(transform) }
    }

    fun setKeyColor(selectedMode: ThemeColor) {
        viewModelScope.launch {
            settingsRepository.saveKeyColor(selectedMode)
        }
    }
    fun setRemoveEmptyLines(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.saveRemoveEmptyLines(enabled)
        }
    }
    fun setLyricsTagLineKeywords(keywords: List<String>) {
        viewModelScope.launch {
            settingsRepository.saveLyricsTagLineKeywords(keywords)
        }
    }

    fun addNonLyricsContentRule(rule: String): Boolean {
        val normalized = normalizeNonLyricsContentRule(rule) ?: return false
        val current = uiState.value.lyricsTagLineKeywords
        if (current.any { it.equals(normalized, ignoreCase = true) }) return false
        setLyricsTagLineKeywords(current + normalized)
        return true
    }

    fun updateNonLyricsContentRule(oldRule: String, newRule: String): Boolean {
        val normalized = normalizeNonLyricsContentRule(newRule) ?: return false
        val current = uiState.value.lyricsTagLineKeywords
        if (current.any { !it.equals(oldRule, ignoreCase = false) && it.equals(normalized, ignoreCase = true) }) {
            return false
        }
        setLyricsTagLineKeywords(current.map { if (it == oldRule) normalized else it })
        return true
    }

    fun removeNonLyricsContentRule(rule: String) {
        setLyricsTagLineKeywords(uiState.value.lyricsTagLineKeywords.filterNot { it == rule })
    }

    fun resetNonLyricsContentRules() {
        setLyricsTagLineKeywords(LyricsProcessingOptions.defaultTagLineKeywords)
    }

    private fun normalizeNonLyricsContentRule(input: String): String? {
        val value = input.trim()
        return value.takeIf { it.isNotEmpty() && !it.contains('\n') && !it.contains('\r') }
    }
    fun setSeparator(separator: ArtistSeparator) {
        viewModelScope.launch {
            settingsRepository.saveSeparator(separator.toText())
        }
    }

    fun setConversionMode(mode: ConversionMode) {
        viewModelScope.launch {
            settingsRepository.saveConversionMode(mode)
        }
    }
    fun setLyricIndexEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.saveLyricIndexEnabled(enabled)
        }
    }

    fun setIgnoreShortAudio(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.saveIgnoreShortAudio(enabled)
        }
    }

    fun setReplayGainTargetLoudness(loudness: Double) {
        viewModelScope.launch {
            settingsRepository.saveReplayGainTargetLoudness(loudness)
        }
    }

    fun setReplayGainPeakMode(mode: ReplayGainPeakMode) {
        viewModelScope.launch {
            settingsRepository.saveReplayGainPeakMode(mode)
        }
    }
    fun setSearchSourceOrder(sources: List<String>) {
        viewModelScope.launch {
            settingsRepository.saveSearchSourceOrder(sources)
        }
    }

    fun setEnabledSearchSources(sources: Set<String>) {
        viewModelScope.launch {
            settingsRepository.saveEnabledSearchSources(sources)
        }
    }
    fun setSearchPageSize(size: Int) {
        viewModelScope.launch {
            settingsRepository.saveSearchPageSize(size)
        }
    }

    fun setSearchSourceTabStyle(style: SearchSourceTabStyle) {
        viewModelScope.launch {
            settingsRepository.saveSearchSourceTabStyle(style)
        }
    }

    fun setShowAllSearchResultFields(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.saveShowAllSearchResultFields(enabled)
        }
    }

    fun updateNetworkSettings(transform: (NetworkSettings) -> NetworkSettings) {
        val save = viewModelScope.async {
            try {
                settingsRepository.updateNetworkSettings(transform)
                true
            } catch (error: kotlinx.coroutines.CancellationException) {
                throw error
            } catch (error: Exception) {
                _events.emit(SettingsEvent.ShowToast(
                    UiMessage.StringResource(R.string.unknown_error, error.message.orEmpty())
                ))
                false
            }
        }
        networkSave = save
        save.invokeOnCompletion { if (networkSave === save) networkSave = null }
    }

    fun setCheckUpdateEnabled(enabled: Boolean) {
        viewModelScope.launch {
            try {
                settingsRepository.saveCheckUpdateEnabled(enabled)
            } catch (error: kotlinx.coroutines.CancellationException) {
                throw error
            } catch (error: Exception) {
                _events.emit(SettingsEvent.ShowToast(
                    UiMessage.StringResource(R.string.unknown_error, error.message.orEmpty())
                ))
            }
        }
    }

    fun setMetadataFieldWriteRules(rules: List<PluginMetadataFieldWriteRule>) {
        viewModelScope.launch {
            settingsRepository.saveMetadataFieldWriteRules(rules)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.saveThemeMode(mode)
        }
    }

    fun exportSettings(context: Context, uri: Uri? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            var destination = uri
            try {
                val jsonString = settingsRepository.exportSettings()
                val bytes = jsonString.toByteArray(Charsets.UTF_8)
                destination = if (uri == null) {
                    DownloadsFileWriter.write(
                        context = context,
                        fileName = "lyrico_settings_backup_${System.currentTimeMillis()}.json",
                        mimeType = "application/json",
                        bytes = bytes,
                    )
                } else {
                    requireNotNull(context.contentResolver.openOutputStream(uri)) { "Settings export returned no output stream: $uri" }.use {
                        it.write(bytes)
                    }
                    uri
                }
                appLogRepository.recordOperation(
                    type = AppLogType.APP,
                    tag = TAG,
                    stage = "Settings exported",
                    detail = "uri=$destination\nbytes=${bytes.size}",
                    level = AppLogLevel.INFO,
                )
                _events.emit(SettingsEvent.ShowToast(UiMessage.StringResource(
                    if (uri == null) R.string.settings_export_downloads_success else R.string.export_success
                )))
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                appLogRepository.recordOperation(
                    type = AppLogType.APP,
                    tag = TAG,
                    stage = "Failed to export settings",
                    detail = "uri=$destination\ndownloads=${uri == null}\n${e.stackTraceToString()}",
                    level = AppLogLevel.ERROR,
                )
                _events.emit(SettingsEvent.ShowToast(UiMessage.StringResource(R.string.export_failed, e.message ?: "Unknown error")))
            }
        }
    }

    fun importSettings(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val jsonString = requireNotNull(context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    inputStream.bufferedReader().use { it.readText() }
                }) { "Settings import returned no input stream: $uri" }
                val success = settingsRepository.importSettings(jsonString)
                if (success) {
                    appLogRepository.log(
                        level = AppLogLevel.INFO,
                        type = AppLogType.APP,
                        tag = TAG,
                        message = "Settings imported",
                        detail = "uri=$uri"
                    )
                    _events.emit(SettingsEvent.ShowToast(
                        UiMessage.StringResource(R.string.import_success)
                    ))
                } else {
                    appLogRepository.log(
                        level = AppLogLevel.WARNING,
                        type = AppLogType.APP,
                        tag = TAG,
                        message = "Settings import rejected: invalid format",
                        detail = "uri=$uri"
                    )
                    _events.emit(SettingsEvent.ShowToast(
                        UiMessage.StringResource(R.string.import_failed_format)
                    ))
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                e.printStackTrace()
                appLogRepository.logException(
                    type = AppLogType.APP,
                    tag = TAG,
                    message = "Failed to import settings: uri=$uri",
                    throwable = e
                )
                _events.emit(SettingsEvent.ShowToast(
                    UiMessage.StringResource(R.string.import_failed, e.message ?: "Unknown error")
                ))
            }
        }
    }

    private companion object {
        const val TAG = "SettingsViewModel"
    }
}
