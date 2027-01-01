package com.lonx.lyrico.data.settings

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.migrations.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.lonx.lyrico.data.editfield.EditFieldConfigJson
import com.lonx.lyrico.data.editfield.EditFieldConfigRepository
import com.lonx.lyrico.data.settings.backup.SettingsBackup
import com.lonx.lyrico.domain.artist.normalizedArtistKey
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonTransformingSerializer
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement

/** 无版本备份和旧版 DataStore 的共同入口，移除时一并删除迁移注册和备份读取分支。 */
internal object LegacySettings : DataMigration<Preferences> {
    fun pluginLayout(context: Context) = SharedPreferencesMigration<Preferences>(
        context, "plugin_manager_preferences", keysToMigrate = setOf("compact_mode"),
    ) { previous, current ->
        val key = SettingsPreferenceKeys.PLUGIN_COMPACT_MODE
        if (current.contains(key)) current else current.toMutablePreferences().apply {
            this[key] = previous.getBoolean("compact_mode", false)
        }
    }

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val names = mapOf(
        "network_settings" to SettingPath.NETWORK_SETTINGS,
        "remove_empty_lines" to SettingPath.REMOVE_EMPTY_LINES,
        "annotation_options" to SettingPath.ANNOTATION_OPTIONS,
        "lyric_format" to SettingPath.LYRIC_FORMAT,
        "sort_by" to SettingPath.SORT_BY,
        "sort_order" to SettingPath.SORT_ORDER,
        "album_sort_by" to SettingPath.ALBUM_SORT_BY,
        "album_sort_order" to SettingPath.ALBUM_SORT_ORDER,
        "artist_sort_by" to SettingPath.ARTIST_SORT_BY,
        "artist_sort_order" to SettingPath.ARTIST_SORT_ORDER,
        "album_grid_columns" to SettingPath.ALBUM_GRID_COLUMNS,
        "separator" to SettingPath.SEPARATOR,
        "roma_enabled" to SettingPath.ROMA_ENABLED,
        "lyric_line_order" to SettingPath.LYRIC_LINE_ORDER,
        "check_update_enabled" to SettingPath.CHECK_UPDATE_ENABLED,
        "translation_enabled" to SettingPath.TRANSLATION_ENABLED,
        "lyric_index_enabled" to SettingPath.LYRIC_INDEX_ENABLED,
        "ignore_short_audio" to SettingPath.IGNORE_SHORT_AUDIO,
        "default_player_component" to SettingPath.DEFAULT_PLAYER_COMPONENT,
        "replay_gain_target_loudness" to SettingPath.REPLAY_GAIN_TARGET_LOUDNESS,
        "replay_gain_peak_mode" to SettingPath.REPLAY_GAIN_PEAK_MODE,
        "search_source_order" to SettingPath.SEARCH_SOURCE_ORDER,
        "enabled_search_sources" to SettingPath.ENABLED_SEARCH_SOURCES,
        "search_page_size" to SettingPath.SEARCH_PAGE_SIZE,
        "search_source_tab_style" to SettingPath.SEARCH_SOURCE_TAB_STYLE,
        "unchecked_search_result_fields" to SettingPath.UNCHECKED_SEARCH_RESULT_FIELDS,
        "show_all_search_result_fields" to SettingPath.SHOW_ALL_SEARCH_RESULT_FIELDS,
        "ui_engine" to SettingPath.UI_ENGINE,
        "theme_mode" to SettingPath.THEME_MODE,
        "only_translation_if_available" to SettingPath.ONLY_TRANSLATION_IF_AVAILABLE,
        "character_mapping_config" to SettingPath.CHARACTER_MAPPING_CONFIG,
        "batch_match_config" to SettingPath.BATCH_MATCH_CONFIG,
        "metadata_field_write_rules" to SettingPath.METADATA_FIELD_WRITE_RULES,
        "source_settings" to SettingPath.SOURCE_SETTINGS,
        "rename_format" to SettingPath.RENAME_FORMAT,
        "conversion_mode" to SettingPath.CONVERSION_MODE,
        "log_retention_option" to SettingPath.LOG_RETENTION_OPTION,
        "key_theme_color" to SettingPath.KEY_THEME_COLOR,
        "monet_enable" to SettingPath.MONET_ENABLE,
        "ui_appearance" to SettingPath.UI_APPEARANCE,
        "artist_split_config" to SettingPath.ARTIST_SPLIT_CONFIG,
        "edit_field_config" to SettingPath.EDIT_FIELD_CONFIG,
    )
    private val preferences = names - setOf("lyric_format", "key_theme_color") + mapOf(
        "lyric_display_mode" to SettingPath.LYRIC_FORMAT,
        "theme_color_argb" to SettingPath.KEY_THEME_COLOR,
    )
    private val keywords = stringPreferencesKey("lyrics_tag_line_keywords")
    private val disabled = stringSetPreferencesKey("disabled_lyrics_tag_line_keywords")

    override suspend fun shouldMigrate(currentData: Preferences): Boolean =
        currentData.asMap().keys.any { it.name in preferences || it == keywords || it == disabled }

    override suspend fun migrate(currentData: Preferences): Preferences {
        val result = currentData.toMutablePreferences()
        val present = currentData.asMap().keys.mapTo(mutableSetOf()) { it.name }
        for ((key, value) in currentData.asMap()) {
            val path = preferences[key.name] ?: continue
            if (path !in present) {
                when (value) {
                    is String -> result[stringPreferencesKey(path)] = if (path == SettingPath.ARTIST_SPLIT_CONFIG) {
                        runCatching { json.encodeToString(json.decodeFromString(ArtistSplitConfigSerializer, value)) }
                            .getOrDefault(value)
                    } else value
                    is Boolean -> result[booleanPreferencesKey(path)] = value
                    is Int -> result[intPreferencesKey(path)] = value
                    is Double -> result[doublePreferencesKey(path)] = value
                    is Set<*> -> result[stringSetPreferencesKey(path)] = value.filterIsInstance<String>().toSet()
                    else -> continue
                }
            }
            result.remove(key)
        }
        val raw = currentData[keywords]
        val off = currentData[disabled]
        result.remove(keywords)
        result.remove(disabled)
        if ((raw != null || off != null) && SettingPath.LYRICS_RULES !in present) {
            val values = if (raw.isNullOrBlank()) SettingsDefaults.LYRICS_TAG_LINE_KEYWORDS
                else runCatching { json.decodeFromString<List<String>>(raw) }.getOrElse { raw.lines() }
            json.writeLyricsCleanupRules(result, rules(values, off))
        }
        return result
    }

    override suspend fun cleanUp() = Unit

    fun readBackup(root: JsonObject, prefs: Preferences): SettingsBackup {
        require("format" !in root && "version" !in root)
        val fields = mutableMapOf<String, JsonElement>()
        for ((key, path) in names) root[key]?.let { fields[path] = it }
        root[keywords.name]?.let {
            val values = json.decodeFromJsonElement<List<String>?>(it) ?: return@let
            val off = root[disabled.name]?.let { data -> json.decodeFromJsonElement<Set<String>?>(data) }
            fields[SettingPath.LYRICS_RULES] = json.encodeToJsonElement(rules(values, off))
        }
        root["artist_split_config"]?.takeUnless { it is kotlinx.serialization.json.JsonNull }?.let {
            fields[SettingPath.ARTIST_SPLIT_CONFIG] =
                json.encodeToJsonElement(json.decodeFromJsonElement(ArtistSplitConfigSerializer, it))
        }
        root["edit_field_visibility_overrides"]?.let {
            val overrides = json.decodeFromJsonElement<Map<String, Boolean>?>(it) ?: return@let
            val config = root["edit_field_config"]?.let { data -> json.decodeFromJsonElement<EditFieldConfigJson?>(data) }
                ?.toConfig(overrides) ?: EditFieldConfigRepository.readConfig(prefs).copy(
                    overrides = EditFieldConfigJson(version = 2, overrides = overrides).toConfig().overrides,
                )
            fields[SettingPath.EDIT_FIELD_CONFIG] = json.encodeToJsonElement(EditFieldConfigJson.from(config))
        }
        require(root.isEmpty() || fields.isNotEmpty())
        val backup = json.decodeFromJsonElement<SettingsBackup>(JsonObject(fields))
        return backup.copy(
            albumGridColumns = backup.albumGridColumns?.coerceIn(2, 4),
            networkSettings = backup.networkSettings?.normalized(),
            enabledSearchSources = backup.enabledSearchSources.orEmpty()
                .ifEmpty { SettingsDefaults.DEFAULT_ENABLED_SEARCH_SOURCES.toList() },
        )
    }

    private fun rules(keywords: List<String>, disabled: Set<String>?): List<TextRule> {
        val values = if (disabled == null) keywords.flatMap { it.split('\n', ',', '，', ';', '；') } else keywords
        return values.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            .map { TextRule(it, enabled = it !in disabled.orEmpty(), id = it) }
    }
}

// 旧配置只保存相对内置列表的改动。本地设置与导入的备份共用同一套转换。
internal object ArtistSplitConfigSerializer :
    JsonTransformingSerializer<ArtistSplitConfig>(ArtistSplitConfig.serializer()) {
    private val legacyJson = Json { ignoreUnknownKeys = true }

    override fun transformDeserialize(element: JsonElement): JsonElement {
        if (element !is JsonObject || "separators" in element || "noSplitArtists" in element) return element
        val legacy = legacyJson.decodeFromJsonElement<LegacyConfig>(element)
        val separators = ArtistSplitConfig.DEFAULT_SEPARATORS.filterNot { it.id in legacy.hiddenBuiltinSeparatorIds }
        // 旧页面不显示内置艺术家，可能已有同名自定义项。保留用户填写的名称和 ID。
        val customArtists = legacy.customNoSplitArtists.map { TextRule(it.name, id = it.id) }
        val customNames = customArtists.mapTo(mutableSetOf()) { it.value.normalizedArtistKey() }
        val artists = ArtistSplitConfig.DEFAULT_NO_SPLIT_ARTISTS
            .filterNot { it.value.normalizedArtistKey() in customNames }
            .map { it.copy(enabled = legacy.builtinNoSplitArtistOverrides[it.id] ?: it.enabled) }
        return legacyJson.encodeToJsonElement(
            ArtistSplitConfig(
                enabled = legacy.enabled,
                separators = separators + legacy.customSeparators,
                noSplitArtists = artists + customArtists,
            )
        )
    }

    @Serializable
    private data class LegacyConfig(
        val enabled: Boolean = true,
        val hiddenBuiltinSeparatorIds: Set<String> = emptySet(),
        val customSeparators: List<TextRule> = emptyList(),
        val builtinNoSplitArtistOverrides: Map<String, Boolean> = emptyMap(),
        val customNoSplitArtists: List<LegacyArtist> = emptyList(),
    )

    @Serializable
    private data class LegacyArtist(val name: String, val id: String = UUID.randomUUID().toString())
}
