package com.lonx.lyrico.data.settings.backup

import com.lonx.lyrico.data.batch.BatchMatchConfig
import com.lonx.lyrico.data.editfield.EditFieldConfigJson
import com.lonx.lyrico.data.lyrics.AnnotationOptions
import com.lonx.lyrico.data.plugin.PluginMetadataFieldWriteRule
import com.lonx.lyrico.data.plugin.SourceSettingsStore
import com.lonx.lyrico.data.rename.CharacterMappingConfig
import com.lonx.lyrico.data.settings.ArtistSplitConfig
import com.lonx.lyrico.data.settings.ArtistSplitConfigSerializer
import com.lonx.lyrico.data.settings.NetworkSettings
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@OptIn(ExperimentalSerializationApi::class)
internal data class SettingsBackup(
    @SerialName("network_settings") val networkSettings: NetworkSettings? = null,
    @SerialName("remove_empty_lines") val removeEmptyLines: Boolean? = null,
    @SerialName("lyrics_tag_line_keywords") val lyricsTagLineKeywords: List<String>? = null,
    @SerialName("disabled_lyrics_tag_line_keywords") val disabledLyricsTagLineKeywords: Set<String>? = null,
    @SerialName("annotation_options") val annotationOptions: AnnotationOptions? = null,
    @SerialName("lyric_format") val lyricFormat: String? = null,
    @SerialName("sort_by") val sortBy: String? = null,
    @SerialName("sort_order") val sortOrder: String? = null,
    @SerialName("album_sort_by") val albumSortBy: String? = null,
    @SerialName("album_sort_order") val albumSortOrder: String? = null,
    @SerialName("artist_sort_by") val artistSortBy: String? = null,
    @SerialName("artist_sort_order") val artistSortOrder: String? = null,
    @SerialName("album_grid_columns") val albumGridColumns: Int? = null,
    @SerialName("separator") val separator: String? = null,
    @SerialName("roma_enabled") val romaEnabled: Boolean? = null,
    @SerialName("lyric_line_order") val lyricLineOrder: List<String>? = null,
    @SerialName("check_update_enabled") val checkUpdateEnabled: Boolean? = null,
    @SerialName("translation_enabled") val translationEnabled: Boolean? = null,
    @SerialName("lyric_index_enabled") val lyricIndexEnabled: Boolean? = null,
    @SerialName("ignore_short_audio") val ignoreShortAudio: Boolean? = null,
    @SerialName("default_player_component") val defaultPlayerComponent: String? = null,
    @SerialName("replay_gain_target_loudness") val replayGainTargetLoudness: Double? = null,
    @SerialName("replay_gain_peak_mode") val replayGainPeakMode: String? = null,
    @SerialName("search_source_order") val searchSourceOrder: List<String>? = null,
    @SerialName("enabled_search_sources") val enabledSearchSources: List<String>? = null,
    @SerialName("search_page_size") val searchPageSize: Int? = null,
    @SerialName("search_source_tab_style") val searchSourceTabStyle: String? = null,
    @SerialName("unchecked_search_result_fields") val uncheckedSearchResultFields: Set<String>? = null,
    @SerialName("show_all_search_result_fields") val showAllSearchResultFields: Boolean? = null,
    @SerialName("ui_engine") val uiEngine: String? = null,
    @SerialName("theme_mode") val themeMode: String? = null,
    @SerialName("only_translation_if_available") val onlyTranslationIfAvailable: Boolean? = null,
    @SerialName("character_mapping_config") val characterMappingConfig: CharacterMappingConfig? = null,
    @SerialName("batch_match_config") val batchMatchConfig: BatchMatchConfig? = null,
    @SerialName("metadata_field_write_rules") val metadataFieldWriteRules: List<PluginMetadataFieldWriteRule>? = null,
    @SerialName("source_settings") val sourceSettings: SourceSettingsStore? = null,
    @SerialName("rename_format") val renameFormat: String? = null,
    @SerialName("conversion_mode") val conversionMode: String? = null,
    @SerialName("log_retention_option") val logRetentionOption: String? = null,
    @SerialName("key_theme_color") val keyThemeColor: Int? = null,
    @SerialName("monet_enable") val monetEnable: Boolean? = null,
    @SerialName("ui_appearance") val uiAppearance: com.lonx.lyrico.data.settings.UiAppearanceSettings? = null,
    @Serializable(with = ArtistSplitConfigSerializer::class)
    @SerialName("artist_split_config") val artistSplitConfig: ArtistSplitConfig? = null,
    /** 旧备份曾使用此字段保存显隐设置。导出时实际配置由 [editFieldConfig] 提供。 */
    @SerialName("edit_field_visibility_overrides") val editFieldVisibilityOverrides: Map<String, Boolean>? = null,
    /** 字段顺序、显隐与自定义标签。 */
    @SerialName("edit_field_config") val editFieldConfig: EditFieldConfigJson? = null
)
