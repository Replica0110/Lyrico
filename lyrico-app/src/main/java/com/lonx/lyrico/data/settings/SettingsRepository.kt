package com.lonx.lyrico.data.settings

import com.lonx.lyrico.data.batch.BatchMatchConfig
import com.lonx.lyrico.data.log.LogRetentionOption
import com.lonx.lyrico.data.lyrics.AnnotationOptions
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.LyricsLineTrack
import com.lonx.lyrico.data.lyrics.LyricsRenderConfig
import com.lonx.lyrico.data.metadata.MetadataFieldTarget
import com.lonx.lyrico.data.plugin.PluginMetadataFieldWriteRule
import com.lonx.lyrico.data.plugin.SourceRuntimeConfig
import com.lonx.lyrico.data.rename.CharacterMappingConfig
import com.lonx.lyrico.data.song.library.AlbumSortBy
import com.lonx.lyrico.data.song.library.AlbumSortInfo
import com.lonx.lyrico.data.song.library.ArtistSortBy
import com.lonx.lyrico.data.song.library.ArtistSortInfo
import com.lonx.lyrico.data.song.library.SongSortBy
import com.lonx.lyrico.data.song.library.SongSortInfo
import com.lonx.lyrico.data.song.library.SortOrder
import com.lonx.lyrico.data.song.search.SearchConfig
import com.lonx.lyrico.data.song.search.SearchSourceTabStyle
import com.lonx.lyrico.data.text.ConversionMode
import java.io.InputStream
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

internal val ALBUM_GRID_COLUMN_RANGE = 2..4

data class ArtistPosterSettings(val folder: String?, val revision: Long)

interface SettingsRepository {
    /** Null only until DataStore emits its first persisted value. */
    val networkSettings: StateFlow<NetworkSettings?>
    suspend fun updateNetworkSettings(transform: (NetworkSettings) -> NetworkSettings)
    val defaultPlayerComponent: Flow<String?>
    suspend fun saveDefaultPlayerComponent(component: String?)
    val proActivated: Flow<Boolean>
    suspend fun activatePro()
    suspend fun deactivatePro()
    val artistPosterFolder: Flow<String?>
    val artistPosterSettings: StateFlow<ArtistPosterSettings?>
    suspend fun refreshArtistPosters()
    suspend fun setArtistPosterFolder(uri: String)
    suspend fun clearArtistPosterFolder()
    val batchMatchConfig: Flow<BatchMatchConfig>
    val metadataFieldWriteRules: Flow<List<PluginMetadataFieldWriteRule>>
    val sourceSettingsByIdFlow: Flow<Map<String, SourceRuntimeConfig>>

    val renameFormat: Flow<String>

    // Flow properties
    val lyricFormat: Flow<LyricsFormat>
    val sortInfo: Flow<SongSortInfo>
    val albumSortInfo: Flow<AlbumSortInfo>
    val artistSortInfo: Flow<ArtistSortInfo>
    val albumGridColumns: Flow<Int>
    val separator: Flow<String>
    val lyricLineOrder: Flow<List<LyricsLineTrack>>
    val romaEnabled: Flow<Boolean>

    val conversionMode: Flow<ConversionMode>

    val translationEnabled: Flow<Boolean>
    val checkUpdateEnabled: Flow<Boolean>
    val lyricIndexEnabled: Flow<Boolean>
    val ignoreShortAudio: Flow<Boolean>
    val replayGainSettings: Flow<ReplayGainSettings>
    val searchSourceOrder: Flow<List<String>>
    val enabledSearchSources: Flow<Set<String>>
    val searchPageSize: Flow<Int>
    val searchSourceTabStyle: Flow<SearchSourceTabStyle>
    val uncheckedSearchResultFields: Flow<Set<MetadataFieldTarget>>
    suspend fun saveUncheckedSearchResultFields(fields: Set<MetadataFieldTarget>)
    val showAllSearchResultFields: Flow<Boolean>
    val pluginCompactMode: Flow<Boolean>
    suspend fun savePluginCompactMode(enabled: Boolean)
    val uiEngine: Flow<UiEngine>
    suspend fun saveUiEngine(engine: UiEngine)
    val themeMode: Flow<ThemeMode>
    val keyColor: Flow<ThemeColor>
    val monetEnable: Flow<Boolean>
    val uiAppearance: Flow<UiAppearanceSettings>
    val onlyTranslationIfAvailable: Flow<Boolean>
    val removeEmptyLines: Flow<Boolean>
    val lyricsCleanupRules: Flow<List<TextRule>>
    val lyricsTagLineKeywords: Flow<List<String>>
    val annotationOptions: Flow<AnnotationOptions>
    val logRetentionOption: Flow<LogRetentionOption>

    val lyricRenderConfigFlow: Flow<LyricsRenderConfig>
    val searchConfigFlow: Flow<SearchConfig>
    val themeConfigFlow: Flow<ThemeConfig>

    val characterMappingConfig: Flow<CharacterMappingConfig>
    val artistSplitConfigFlow: Flow<ArtistSplitConfig>
    val artistIndexRebuildPending: Flow<Boolean>
    // Suspend functions for operations that might block or are one-off
    suspend fun getLastScanTime(): Long
    
    // Save functions
    suspend fun saveLyricDisplayMode(mode: LyricsFormat)
    suspend fun saveSongSortBy(sortBy: SongSortBy)
    suspend fun saveSongSortOrder(order: SortOrder)
    suspend fun saveArtistSortBy(sortBy: ArtistSortBy)
    suspend fun saveArtistSortOrder(order: SortOrder)
    suspend fun saveAlbumSortBy(sortBy: AlbumSortBy)
    suspend fun saveAlbumSortOrder(order: SortOrder)
    suspend fun saveAlbumGridColumns(columns: Int)
    suspend fun saveSeparator(separator: String)
    suspend fun saveLyricLineOrder(order: List<LyricsLineTrack>)
    suspend fun saveRomaEnabled(enabled: Boolean)
    suspend fun saveConversionMode(mode: ConversionMode)
    suspend fun saveCheckUpdateEnabled(enabled: Boolean)
    suspend fun saveTranslationEnabled(enabled: Boolean)
    suspend fun saveLyricIndexEnabled(enabled: Boolean)
    suspend fun saveIgnoreShortAudio(enabled: Boolean)
    suspend fun saveReplayGainTargetLoudness(loudness: Double)
    suspend fun saveReplayGainPeakMode(mode: ReplayGainPeakMode)
    suspend fun getReplayGainSettings(): ReplayGainSettings
    suspend fun saveLastScanTime(time: Long)
    suspend fun saveSearchSourceOrder(sources: List<String>)
    suspend fun saveEnabledSearchSources(sources: Set<String>)
    suspend fun saveSearchPageSize(size: Int)
    suspend fun saveSearchSourceTabStyle(style: SearchSourceTabStyle)
    suspend fun saveShowAllSearchResultFields(enabled: Boolean)
    suspend fun saveThemeMode(mode: ThemeMode)
    suspend fun saveKeyColor(selectedKeyColor: ThemeColor)
    suspend fun saveMonetEnable(enabled: Boolean)
    suspend fun updateUiAppearance(transform: (UiAppearanceSettings) -> UiAppearanceSettings)
    suspend fun saveOnlyTranslationIfAvailable(enabled: Boolean)
    suspend fun saveRemoveEmptyLines(enabled: Boolean)
    suspend fun updateLyricsCleanupRules(transform: (List<TextRule>) -> List<TextRule>)
    suspend fun updateAnnotationOptions(transform: (AnnotationOptions) -> AnnotationOptions)
    suspend fun saveLogRetentionOption(option: LogRetentionOption)
    suspend fun getLyricRenderConfig(): LyricsRenderConfig
    suspend fun exportSettings(): ByteArray
    suspend fun importSettings(input: InputStream): Boolean
    suspend fun saveBatchMatchConfig(config: BatchMatchConfig)
    suspend fun saveMetadataFieldWriteRules(rules: List<PluginMetadataFieldWriteRule>)
    suspend fun saveSourceSettings(sourceId: String, values: Map<String, String>)
    suspend fun getSourceSettings(sourceId: String): SourceRuntimeConfig
    suspend fun removePluginSettings(pluginId: String)
    suspend fun saveRenameFormat(format: String)
    suspend fun saveCharacterMappingConfig(config: CharacterMappingConfig)
    // 更新指定规则中的字符映射
    suspend fun updateCharacterMappingInRule(ruleId: String, charMappings: Map<String, String?>)
    suspend fun getCharacterMappingConfig(): CharacterMappingConfig
    suspend fun getBatchMatchConfig(): BatchMatchConfig
    suspend fun getMetadataFieldWriteRules(): List<PluginMetadataFieldWriteRule>
    suspend fun updateArtistSplitConfig(transform: (ArtistSplitConfig) -> ArtistSplitConfig)
    suspend fun markArtistIndexRebuilt(indexedConfig: ArtistSplitConfig)
    suspend fun getLibraryIndexVersion(): Int
    suspend fun saveLibraryIndexVersion(version: Int)
}
