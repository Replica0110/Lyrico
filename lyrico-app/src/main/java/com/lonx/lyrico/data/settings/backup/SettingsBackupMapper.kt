package com.lonx.lyrico.data.settings.backup

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import com.lonx.lyrico.data.batch.BatchMatchConfig
import com.lonx.lyrico.data.editfield.EditFieldConfigJson
import com.lonx.lyrico.data.editfield.EditFieldConfigRepository
import com.lonx.lyrico.data.log.LogRetentionOption
import com.lonx.lyrico.data.plugin.PluginMetadataFieldWriteRule
import com.lonx.lyrico.data.rename.CharacterMappingConfig
import com.lonx.lyrico.data.settings.ArtistSplitConfig
import com.lonx.lyrico.data.settings.ReplayGainPeakMode
import com.lonx.lyrico.data.settings.SettingsDefaults
import com.lonx.lyrico.data.settings.SettingsPreferenceKeys
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.settings.csvToIds
import com.lonx.lyrico.data.settings.decodeAnnotationOptions
import com.lonx.lyrico.data.settings.decodeLyricLineOrder
import com.lonx.lyrico.data.settings.decodeSourceSettingsStore
import com.lonx.lyrico.data.settings.decodeUiAppearance
import com.lonx.lyrico.data.settings.disabledValues
import com.lonx.lyrico.data.settings.encodeAnnotationOptions
import com.lonx.lyrico.data.settings.idsToCsv
import com.lonx.lyrico.data.settings.lyricsCleanupRules
import com.lonx.lyrico.data.settings.readLyricsCleanupRules
import com.lonx.lyrico.data.settings.readNetworkSettings
import com.lonx.lyrico.data.settings.writeLyricsCleanupRules
import com.lonx.lyrico.data.song.search.SearchSourceTabStyle
import kotlinx.serialization.json.Json


internal class SettingsBackupMapper(private val json: Json) {
    fun fromPreferences(
        prefs: Preferences,
        characterMapping: CharacterMappingConfig,
        batchMatchConfig: BatchMatchConfig,
        artistSplitConfig: ArtistSplitConfig,
        metadataFieldWriteRules: List<PluginMetadataFieldWriteRule>,
    ): SettingsBackup {
        val rules = json.readLyricsCleanupRules(prefs)
        return SettingsBackup(
            removeEmptyLines = prefs[SettingsPreferenceKeys.REMOVE_EMPTY_LINES]
                ?: SettingsDefaults.REMOVE_EMPTY_LINES,
            lyricsTagLineKeywords = rules.map { it.value },
            disabledLyricsTagLineKeywords = rules.disabledValues(),

            annotationOptions = json.decodeAnnotationOptions(prefs[SettingsPreferenceKeys.ANNOTATION_OPTIONS]),
            lyricFormat = prefs[SettingsPreferenceKeys.LYRIC_FORMAT]
                ?: SettingsDefaults.LYRIC_FORMAT.name,

            sortBy = prefs[SettingsPreferenceKeys.SORT_BY]
                ?: SettingsDefaults.SORT_BY.name,

            sortOrder = prefs[SettingsPreferenceKeys.SORT_ORDER]
                ?: SettingsDefaults.SORT_ORDER.name,

            albumSortBy = prefs[SettingsPreferenceKeys.ALBUM_SORT_BY]
                ?: SettingsDefaults.ALBUM_SORT_BY.name,

            albumSortOrder = prefs[SettingsPreferenceKeys.ALBUM_SORT_ORDER]
                ?: SettingsDefaults.ALBUM_SORT_ORDER.name,

            artistSortBy = prefs[SettingsPreferenceKeys.ARTIST_SORT_BY]
                ?: SettingsDefaults.ARTIST_SORT_BY.name,

            artistSortOrder = prefs[SettingsPreferenceKeys.ARTIST_SORT_ORDER]
                ?: SettingsDefaults.ARTIST_SORT_ORDER.name,

            albumGridColumns = prefs[SettingsPreferenceKeys.ALBUM_GRID_COLUMNS]
                ?: SettingsDefaults.ALBUM_GRID_COLUMNS,

            separator = prefs[SettingsPreferenceKeys.SEPARATOR]
                ?: SettingsDefaults.SEPARATOR,

            lyricLineOrder = decodeLyricLineOrder(prefs[SettingsPreferenceKeys.LYRIC_LINE_ORDER]).map { it.name },

            romaEnabled = prefs[SettingsPreferenceKeys.ROMA_ENABLED]
                ?: SettingsDefaults.ROMA_ENABLED,

            checkUpdateEnabled = prefs[SettingsPreferenceKeys.CHECK_UPDATE_ENABLED]
                ?: SettingsDefaults.CHECK_UPDATE_ENABLED,

            translationEnabled = prefs[SettingsPreferenceKeys.TRANSLATION_ENABLED]
                ?: SettingsDefaults.TRANSLATION_ENABLED,

            lyricIndexEnabled = prefs[SettingsPreferenceKeys.LYRIC_INDEX_ENABLED] ?: false,
            defaultPlayerComponent = prefs[SettingsPreferenceKeys.DEFAULT_PLAYER_COMPONENT].orEmpty(),
            ignoreShortAudio = prefs[SettingsPreferenceKeys.IGNORE_SHORT_AUDIO]
                ?: SettingsDefaults.IGNORE_SHORT_AUDIO,

            replayGainTargetLoudness = prefs[SettingsPreferenceKeys.REPLAY_GAIN_TARGET_LOUDNESS]
                ?: SettingsDefaults.REPLAY_GAIN_TARGET_LOUDNESS,
            replayGainPeakMode = prefs[SettingsPreferenceKeys.REPLAY_GAIN_PEAK_MODE]
                ?: SettingsDefaults.REPLAY_GAIN_PEAK_MODE.name,

            searchSourceOrder = (prefs[SettingsPreferenceKeys.SEARCH_SOURCE_ORDER] ?: SettingsDefaults.SEARCH_SOURCE_ORDER.idsToCsv()).csvToIds(),

            enabledSearchSources = (prefs[SettingsPreferenceKeys.ENABLED_SEARCH_SOURCES] ?: SettingsDefaults.SEARCH_SOURCE_ORDER.idsToCsv()).csvToIds(),

            searchPageSize = prefs[SettingsPreferenceKeys.SEARCH_PAGE_SIZE]
                ?: SettingsDefaults.SEARCH_PAGE_SIZE,
            searchSourceTabStyle = prefs[SettingsPreferenceKeys.SEARCH_SOURCE_TAB_STYLE]
                ?: SettingsDefaults.SEARCH_SOURCE_TAB_STYLE.name,
            uncheckedSearchResultFields = prefs[SettingsPreferenceKeys.UNCHECKED_SEARCH_RESULT_FIELDS].orEmpty(),
            showAllSearchResultFields = prefs[SettingsPreferenceKeys.SHOW_ALL_SEARCH_RESULT_FIELDS]
                ?: SettingsDefaults.SHOW_ALL_SEARCH_RESULT_FIELDS,
            networkSettings = json.readNetworkSettings(prefs),

            uiEngine = UiEngine.fromValue(prefs[SettingsPreferenceKeys.UI_ENGINE]).value,
            themeMode = prefs[SettingsPreferenceKeys.THEME_MODE]
                ?: SettingsDefaults.THEME_MODE.name,
            monetEnable = prefs[SettingsPreferenceKeys.MONET_ENABLE]
                ?: SettingsDefaults.MONET_ENABLE,
            uiAppearance = json.decodeUiAppearance(prefs[SettingsPreferenceKeys.UI_APPEARANCE]),
            keyThemeColor = prefs[SettingsPreferenceKeys.KEY_THEME_COLOR] ?: SettingsDefaults.KEY_THEME_COLOR,

            onlyTranslationIfAvailable = prefs[SettingsPreferenceKeys.ONLY_TRANSLATION_IF_AVAILABLE]
                ?: SettingsDefaults.ONLY_TRANSLATION_IF_AVAILABLE,

            characterMappingConfig = characterMapping,
            metadataFieldWriteRules = metadataFieldWriteRules,
            sourceSettings = json.decodeSourceSettingsStore(prefs[SettingsPreferenceKeys.SOURCE_SETTINGS]),
            renameFormat = prefs[SettingsPreferenceKeys.RENAME_FORMAT]
                ?: SettingsDefaults.RENAME_FORMAT,
            batchMatchConfig = batchMatchConfig,
            conversionMode = prefs[SettingsPreferenceKeys.CONVERSION_MODE]
                ?: SettingsDefaults.CONVERSION_MODE.name,
            logRetentionOption = prefs[SettingsPreferenceKeys.LOG_RETENTION_OPTION]
                ?: SettingsDefaults.LOG_RETENTION_OPTION.name,
            artistSplitConfig = artistSplitConfig,
            editFieldConfig = EditFieldConfigJson.from(EditFieldConfigRepository.readConfig(prefs)),
        )
    }

    fun restore(backup: SettingsBackup, prefs: MutablePreferences) {
        backup.removeEmptyLines?.let { prefs[SettingsPreferenceKeys.REMOVE_EMPTY_LINES] = it }
        backup.lyricsTagLineKeywords?.let {
            json.writeLyricsCleanupRules(prefs, lyricsCleanupRules(it, backup.disabledLyricsTagLineKeywords))
        }
        backup.annotationOptions?.let {
            prefs[SettingsPreferenceKeys.ANNOTATION_OPTIONS] = json.encodeAnnotationOptions(it)
        }
        backup.lyricFormat?.let { prefs[SettingsPreferenceKeys.LYRIC_FORMAT] = it }
        backup.sortBy?.let { prefs[SettingsPreferenceKeys.SORT_BY] = it }
        backup.sortOrder?.let { prefs[SettingsPreferenceKeys.SORT_ORDER] = it }
        backup.albumSortBy?.let { prefs[SettingsPreferenceKeys.ALBUM_SORT_BY] = it }
        backup.albumSortOrder?.let { prefs[SettingsPreferenceKeys.ALBUM_SORT_ORDER] = it }
        backup.artistSortBy?.let { prefs[SettingsPreferenceKeys.ARTIST_SORT_BY] = it }
        backup.artistSortOrder?.let { prefs[SettingsPreferenceKeys.ARTIST_SORT_ORDER] = it }
        backup.albumGridColumns?.let {
            prefs[SettingsPreferenceKeys.ALBUM_GRID_COLUMNS] = it.coerceIn(2, 4)
        }
        backup.separator?.let { prefs[SettingsPreferenceKeys.SEPARATOR] = it }
        backup.romaEnabled?.let { prefs[SettingsPreferenceKeys.ROMA_ENABLED] = it }
        backup.lyricLineOrder?.let { names ->
            prefs[SettingsPreferenceKeys.LYRIC_LINE_ORDER] =
                decodeLyricLineOrder(names.joinToString(",")).joinToString(",") { it.name }
        }

        backup.checkUpdateEnabled?.let { prefs[SettingsPreferenceKeys.CHECK_UPDATE_ENABLED] = it }
        backup.translationEnabled?.let { prefs[SettingsPreferenceKeys.TRANSLATION_ENABLED] = it }
        backup.lyricIndexEnabled?.let { prefs[SettingsPreferenceKeys.LYRIC_INDEX_ENABLED] = it }
        backup.ignoreShortAudio?.let { prefs[SettingsPreferenceKeys.IGNORE_SHORT_AUDIO] = it }
        backup.defaultPlayerComponent?.let {
            if (it.isBlank()) prefs.remove(SettingsPreferenceKeys.DEFAULT_PLAYER_COMPONENT)
            else prefs[SettingsPreferenceKeys.DEFAULT_PLAYER_COMPONENT] = it
        }
        backup.replayGainTargetLoudness?.let {
            prefs[SettingsPreferenceKeys.REPLAY_GAIN_TARGET_LOUDNESS] = it
        }
        backup.replayGainPeakMode?.let { modeName ->
            runCatching { ReplayGainPeakMode.valueOf(modeName) }
                .getOrNull()
                ?.let { prefs[SettingsPreferenceKeys.REPLAY_GAIN_PEAK_MODE] = it.name }
        }
        backup.searchSourceOrder?.let { list ->
            prefs[SettingsPreferenceKeys.SEARCH_SOURCE_ORDER] = list.idsToCsv()
        }

        // 启用源为 null 或空时回落到默认列表
        if (backup.enabledSearchSources.isNullOrEmpty()) {
            prefs[SettingsPreferenceKeys.ENABLED_SEARCH_SOURCES] =
                SettingsDefaults.DEFAULT_ENABLED_SEARCH_SOURCES.idsToCsv()
        } else {
            // 使用导入的启用源列表，直接映射而不补齐缺失源
            prefs[SettingsPreferenceKeys.ENABLED_SEARCH_SOURCES] =
                backup.enabledSearchSources.idsToCsv()
        }

        backup.searchPageSize?.let { prefs[SettingsPreferenceKeys.SEARCH_PAGE_SIZE] = it }
        backup.searchSourceTabStyle?.let { styleName ->
            runCatching { SearchSourceTabStyle.valueOf(styleName) }
                .getOrNull()
                ?.let { prefs[SettingsPreferenceKeys.SEARCH_SOURCE_TAB_STYLE] = it.name }
        }
        backup.uncheckedSearchResultFields?.let {
            prefs[SettingsPreferenceKeys.UNCHECKED_SEARCH_RESULT_FIELDS] = it
        }
        backup.showAllSearchResultFields?.let {
            prefs[SettingsPreferenceKeys.SHOW_ALL_SEARCH_RESULT_FIELDS] = it
        }
        backup.networkSettings?.let {
            prefs[SettingsPreferenceKeys.NETWORK_SETTINGS] = json.encodeToString(it.normalized())
        }
        backup.uiEngine?.let { prefs[SettingsPreferenceKeys.UI_ENGINE] = UiEngine.fromValue(it).value }
        backup.themeMode?.let { prefs[SettingsPreferenceKeys.THEME_MODE] = it }
        backup.monetEnable?.let { prefs[SettingsPreferenceKeys.MONET_ENABLE] = it }
        backup.uiAppearance?.let {
            prefs[SettingsPreferenceKeys.UI_APPEARANCE] = json.encodeToString(it)
        }
        backup.keyThemeColor?.let { prefs[SettingsPreferenceKeys.KEY_THEME_COLOR] = it }
        backup.onlyTranslationIfAvailable?.let {
            prefs[SettingsPreferenceKeys.ONLY_TRANSLATION_IF_AVAILABLE] = it
        }
        backup.characterMappingConfig?.let { config ->
            prefs[SettingsPreferenceKeys.CHARACTER_MAPPING_CONFIG] = json.encodeToString(config)
        }
        backup.metadataFieldWriteRules?.let { rules ->
            prefs[SettingsPreferenceKeys.METADATA_FIELD_WRITE_RULES] =
                json.encodeToString(rules)
        }
        backup.sourceSettings?.let { store ->
            prefs[SettingsPreferenceKeys.SOURCE_SETTINGS] = json.encodeToString(store)
        }
        backup.renameFormat?.let { prefs[SettingsPreferenceKeys.RENAME_FORMAT]  = it }
        backup.batchMatchConfig?.let { config ->
            prefs[SettingsPreferenceKeys.BATCH_MATCH_CONFIG] = json.encodeToString(config)
        }
        backup.conversionMode?.let { prefs[SettingsPreferenceKeys.CONVERSION_MODE] = it }
        backup.logRetentionOption?.let { optionName ->
            runCatching { LogRetentionOption.valueOf(optionName) }
                .getOrNull()
                ?.let { prefs[SettingsPreferenceKeys.LOG_RETENTION_OPTION] = it.name }
        }
        backup.artistSplitConfig?.let { config ->
            prefs[SettingsPreferenceKeys.ARTIST_SPLIT_CONFIG] = json.encodeToString(config)
            prefs[SettingsPreferenceKeys.ARTIST_INDEX_REBUILD_PENDING] = true
            prefs[SettingsPreferenceKeys.LIBRARY_INDEX_VERSION] = 0
        }
        if (backup.editFieldConfig != null || backup.editFieldVisibilityOverrides != null) {
            val config = backup.editFieldConfig?.toConfig(backup.editFieldVisibilityOverrides.orEmpty())
                ?: EditFieldConfigRepository.readConfig(prefs).copy(
                    overrides = EditFieldConfigJson(
                        version = 2,
                        overrides = backup.editFieldVisibilityOverrides.orEmpty(),
                    ).toConfig().overrides,
                )
            EditFieldConfigRepository.writeConfig(prefs, config)
        }
    }
}
