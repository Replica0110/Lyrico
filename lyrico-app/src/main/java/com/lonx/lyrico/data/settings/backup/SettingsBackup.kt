package com.lonx.lyrico.data.settings.backup

import com.lonx.lyrico.data.batch.BatchMatchConfig
import com.lonx.lyrico.data.editfield.EditFieldConfigJson
import com.lonx.lyrico.data.log.LogRetentionOption
import com.lonx.lyrico.data.lyrics.AnnotationOptions
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.plugin.PluginMetadataFieldWriteRule
import com.lonx.lyrico.data.plugin.PluginPreferences
import com.lonx.lyrico.data.plugin.PluginSubscriptionPreference
import com.lonx.lyrico.data.plugin.SourceSettingsStore
import com.lonx.lyrico.data.rename.CharacterMappingConfig
import com.lonx.lyrico.data.settings.ALBUM_GRID_COLUMN_RANGE
import com.lonx.lyrico.data.settings.AppLanguage
import com.lonx.lyrico.data.settings.ArtistSplitConfig
import com.lonx.lyrico.data.settings.NetworkSettings
import com.lonx.lyrico.data.settings.ReplayGainPeakMode
import com.lonx.lyrico.data.settings.SettingPath
import com.lonx.lyrico.data.settings.TextRule
import com.lonx.lyrico.data.settings.ThemeMode
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.library.AlbumSortBy
import com.lonx.lyrico.data.song.library.ArtistSortBy
import com.lonx.lyrico.data.song.library.SongSortBy
import com.lonx.lyrico.data.song.library.SortOrder
import com.lonx.lyrico.data.song.search.SearchSourceTabStyle
import com.lonx.lyrico.data.text.ConversionMode
import com.lonx.lyrico.plugin.requirePluginUrl
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
internal data class SettingsBackup(
    @SerialName(SettingPath.LANGUAGE) val language: AppLanguage? = null,
    @SerialName(SettingPath.NETWORK_SETTINGS) val networkSettings: NetworkSettings? = null,
    @SerialName(SettingPath.REMOVE_EMPTY_LINES) val removeEmptyLines: Boolean? = null,
    @SerialName(SettingPath.LYRICS_RULES) val lyricsRules: List<TextRule>? = null,
    @SerialName(SettingPath.ANNOTATION_OPTIONS) val annotationOptions: AnnotationOptions? = null,
    @SerialName(SettingPath.LYRIC_FORMAT) val lyricFormat: String? = null,
    @SerialName(SettingPath.SORT_BY) val sortBy: String? = null,
    @SerialName(SettingPath.SORT_ORDER) val sortOrder: String? = null,
    @SerialName(SettingPath.ALBUM_SORT_BY) val albumSortBy: String? = null,
    @SerialName(SettingPath.ALBUM_SORT_ORDER) val albumSortOrder: String? = null,
    @SerialName(SettingPath.ARTIST_SORT_BY) val artistSortBy: String? = null,
    @SerialName(SettingPath.ARTIST_SORT_ORDER) val artistSortOrder: String? = null,
    @SerialName(SettingPath.ALBUM_GRID_COLUMNS) val albumGridColumns: Int? = null,
    @SerialName(SettingPath.SEPARATOR) val separator: String? = null,
    @SerialName(SettingPath.ROMA_ENABLED) val romaEnabled: Boolean? = null,
    @SerialName(SettingPath.LYRIC_LINE_ORDER) val lyricLineOrder: List<String>? = null,
    @SerialName(SettingPath.CHECK_UPDATE_ENABLED) val checkUpdateEnabled: Boolean? = null,
    @SerialName(SettingPath.TRANSLATION_ENABLED) val translationEnabled: Boolean? = null,
    @SerialName(SettingPath.LYRIC_INDEX_ENABLED) val lyricIndexEnabled: Boolean? = null,
    @SerialName(SettingPath.IGNORE_SHORT_AUDIO) val ignoreShortAudio: Boolean? = null,
    @SerialName(SettingPath.DEFAULT_PLAYER_COMPONENT) val defaultPlayerComponent: String? = null,
    @SerialName(SettingPath.REPLAY_GAIN_TARGET_LOUDNESS) val replayGainTargetLoudness: Double? = null,
    @SerialName(SettingPath.REPLAY_GAIN_PEAK_MODE) val replayGainPeakMode: String? = null,
    @SerialName(SettingPath.SEARCH_SOURCE_ORDER) val searchSourceOrder: List<String>? = null,
    @SerialName(SettingPath.ENABLED_SEARCH_SOURCES) val enabledSearchSources: List<String>? = null,
    @SerialName(SettingPath.SEARCH_PAGE_SIZE) val searchPageSize: Int? = null,
    @SerialName(SettingPath.SEARCH_SOURCE_TAB_STYLE) val searchSourceTabStyle: String? = null,
    @SerialName(SettingPath.UNCHECKED_SEARCH_RESULT_FIELDS) val uncheckedSearchResultFields: Set<String>? = null,
    @SerialName(SettingPath.SHOW_ALL_SEARCH_RESULT_FIELDS) val showAllSearchResultFields: Boolean? = null,
    @SerialName(SettingPath.UI_ENGINE) val uiEngine: String? = null,
    @SerialName(SettingPath.THEME_MODE) val themeMode: String? = null,
    @SerialName(SettingPath.ONLY_TRANSLATION_IF_AVAILABLE) val onlyTranslationIfAvailable: Boolean? = null,
    @SerialName(SettingPath.CHARACTER_MAPPING_CONFIG) val characterMappingConfig: CharacterMappingConfig? = null,
    @SerialName(SettingPath.BATCH_MATCH_CONFIG) val batchMatchConfig: BatchMatchConfig? = null,
    @SerialName(SettingPath.METADATA_FIELD_WRITE_RULES) val metadataFieldWriteRules: List<PluginMetadataFieldWriteRule>? = null,
    @SerialName(SettingPath.PLUGINS) val plugins: PluginPreferences? = null,
    @SerialName(SettingPath.PLUGIN_NAMES) val pluginNames: Map<String, String>? = null,
    @SerialName(SettingPath.PLUGIN_SUBSCRIPTIONS) val subscriptions: List<PluginSubscriptionPreference>? = null,
    @SerialName(SettingPath.PLUGIN_COMPACT_MODE) val pluginCompactMode: Boolean? = null,
    @SerialName(SettingPath.SOURCE_SETTINGS) val sourceSettings: SourceSettingsStore? = null,
    @SerialName(SettingPath.RENAME_FORMAT) val renameFormat: String? = null,
    @SerialName(SettingPath.CONVERSION_MODE) val conversionMode: String? = null,
    @SerialName(SettingPath.LOG_RETENTION_OPTION) val logRetentionOption: String? = null,
    @SerialName(SettingPath.KEY_THEME_COLOR) val keyThemeColor: Int? = null,
    @SerialName(SettingPath.MONET_ENABLE) val monetEnable: Boolean? = null,
    @SerialName(SettingPath.UI_APPEARANCE) val uiAppearance: com.lonx.lyrico.data.settings.UiAppearanceSettings? = null,
    @SerialName(SettingPath.ARTIST_SPLIT_CONFIG) val artistSplitConfig: ArtistSplitConfig? = null,
    @SerialName(SettingPath.ARTIST_POSTER_FOLDER) val artistPosterFolder: String? = null,
    /** 字段顺序、显隐与自定义标签。 */
    @SerialName(SettingPath.EDIT_FIELD_CONFIG) val editFieldConfig: EditFieldConfigJson? = null,
    @Transient val legacyFieldVisibility: Map<String, Boolean>? = null,
)

// 导出和恢复时使用同一套校验，避免生成无法恢复的备份。
internal fun SettingsBackup.validate() {
    lyricFormat?.let { LyricsFormat.valueOf(it) }
    themeMode?.let { ThemeMode.valueOf(it) }
    conversionMode?.let { ConversionMode.valueOf(it) }
    uiEngine?.let { value -> require(UiEngine.entries.any { it.value == value }) }
    sortBy?.let { SongSortBy.valueOf(it) }
    albumSortBy?.let { AlbumSortBy.valueOf(it) }
    artistSortBy?.let { ArtistSortBy.valueOf(it) }
    listOfNotNull(sortOrder, albumSortOrder, artistSortOrder).forEach { SortOrder.valueOf(it) }
    albumGridColumns?.let { require(it in ALBUM_GRID_COLUMN_RANGE) }
    searchPageSize?.let { require(it > 0) }
    searchSourceTabStyle?.let { SearchSourceTabStyle.valueOf(it) }
    logRetentionOption?.let { LogRetentionOption.valueOf(it) }
    replayGainPeakMode?.let { ReplayGainPeakMode.valueOf(it) }
    networkSettings?.let { require(it == it.normalized()) }
    subscriptions?.let { entries ->
        val urls = mutableSetOf<String>()
        for (entry in entries) {
            require(entry.name.isNotBlank() && requirePluginUrl(entry.url) == entry.url && urls.add(entry.url))
        }
    }
    for (rules in listOfNotNull(lyricsRules, artistSplitConfig?.separators, artistSplitConfig?.noSplitArtists)) {
        val ids = mutableSetOf<String>()
        for (rule in rules) {
            require(rule.id.isNotBlank() && ids.add(rule.id))
            require(rule.value.isNotBlank() && '\n' !in rule.value && '\r' !in rule.value)
        }
    }
}
