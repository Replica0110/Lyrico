package com.lonx.lyrico.data.settings

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.lonx.lyrico.data.lyrics.AnnotationOptions
import com.lonx.lyrico.data.lyrics.LyricsLineTrack
import com.lonx.lyrico.data.lyrics.normalizedLyricsLineOrder
import com.lonx.lyrico.data.plugin.SourceSettingsStore
import com.lonx.lyrico.phonetics.PhoneticLanguage
import com.lonx.lyrico.phonetics.normalizeReadingOverrides
import kotlinx.serialization.json.Json


internal object SettingsPreferenceKeys {
    val NETWORK_SETTINGS = stringPreferencesKey("network_settings")
    val RENAME_FORMAT = stringPreferencesKey("rename_format")
    val REMOVE_EMPTY_LINES = booleanPreferencesKey("remove_empty_lines")
    val LYRICS_TAG_LINE_KEYWORDS = stringPreferencesKey("lyrics_tag_line_keywords")
    val DISABLED_LYRICS_TAG_LINE_KEYWORDS = stringSetPreferencesKey("disabled_lyrics_tag_line_keywords")
    val ANNOTATION_OPTIONS = stringPreferencesKey("annotation_options")
    val LYRIC_FORMAT = stringPreferencesKey("lyric_display_mode")
    val LAST_SCAN_TIME = longPreferencesKey("last_scan_time")
    val SORT_BY = stringPreferencesKey("sort_by")
    val SORT_ORDER = stringPreferencesKey("sort_order")
    val ALBUM_SORT_BY = stringPreferencesKey("album_sort_by")
    val ALBUM_SORT_ORDER = stringPreferencesKey("album_sort_order")
    val ARTIST_SORT_BY = stringPreferencesKey("artist_sort_by")
    val ARTIST_SORT_ORDER = stringPreferencesKey("artist_sort_order")
    val ALBUM_GRID_COLUMNS = intPreferencesKey("album_grid_columns")
    val SEPARATOR = stringPreferencesKey("separator")
    val LYRIC_LINE_ORDER = stringPreferencesKey("lyric_line_order")
    val ROMA_ENABLED = booleanPreferencesKey("roma_enabled")
    val CHECK_UPDATE_ENABLED = booleanPreferencesKey("check_update_enabled")
    val TRANSLATION_ENABLED = booleanPreferencesKey("translation_enabled")
    val LYRIC_INDEX_ENABLED = booleanPreferencesKey("lyric_index_enabled")
    val IGNORE_SHORT_AUDIO = booleanPreferencesKey("ignore_short_audio")
    val DEFAULT_PLAYER_COMPONENT = stringPreferencesKey("default_player_component")
    val SEARCH_SOURCE_ORDER = stringPreferencesKey("search_source_order")
    val ENABLED_SEARCH_SOURCES = stringPreferencesKey("enabled_search_sources")
    val SEARCH_PAGE_SIZE = intPreferencesKey("search_page_size")
    val SEARCH_SOURCE_TAB_STYLE = stringPreferencesKey("search_source_tab_style")
    val UNCHECKED_SEARCH_RESULT_FIELDS = stringSetPreferencesKey("unchecked_search_result_fields")
    val SHOW_ALL_SEARCH_RESULT_FIELDS = booleanPreferencesKey("show_all_search_result_fields")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val UI_ENGINE = stringPreferencesKey("ui_engine")
    val MONET_ENABLE = booleanPreferencesKey("monet_enable")
    val UI_APPEARANCE = stringPreferencesKey("ui_appearance")

    val KEY_THEME_COLOR = intPreferencesKey("theme_color_argb")
    val ONLY_TRANSLATION_IF_AVAILABLE = booleanPreferencesKey("only_translation_if_available")
    val CHARACTER_MAPPING_CONFIG = stringPreferencesKey("character_mapping_config")
    val BATCH_MATCH_CONFIG = stringPreferencesKey("batch_match_config")
    val METADATA_FIELD_WRITE_RULES = stringPreferencesKey("metadata_field_write_rules")
    val SOURCE_SETTINGS = stringPreferencesKey("source_settings")
    val CONVERSION_MODE = stringPreferencesKey("conversion_mode")
    val LOG_RETENTION_OPTION = stringPreferencesKey("log_retention_option")
    val ARTIST_SPLIT_CONFIG = stringPreferencesKey("artist_split_config")
    val ARTIST_INDEX_REBUILD_PENDING = booleanPreferencesKey("artist_index_rebuild_pending")
    val LIBRARY_INDEX_VERSION = intPreferencesKey("library_index_version")
    val REPLAY_GAIN_TARGET_LOUDNESS = doublePreferencesKey("replay_gain_target_loudness")
    val REPLAY_GAIN_PEAK_MODE = stringPreferencesKey("replay_gain_peak_mode")
}

internal fun Json.decodeUiAppearance(raw: String?): UiAppearanceSettings =
    raw?.let { runCatching { decodeFromString<UiAppearanceSettings>(it) }.getOrNull() }
        ?: UiAppearanceSettings()

internal fun Json.decodeSourceSettingsStore(raw: String?): SourceSettingsStore {
    return raw
        ?.takeIf { it.isNotBlank() }
        ?.let {
            runCatching {
                decodeFromString<SourceSettingsStore>(it)
            }.getOrNull()
        }
        ?: SourceSettingsStore()
}

internal fun Json.decodeAnnotationOptions(raw: String?): AnnotationOptions =
    raw?.let { runCatching { decodeFromString<AnnotationOptions>(it) }.getOrNull()?.normalizedReadings() }
        ?: AnnotationOptions()

internal fun Json.encodeAnnotationOptions(options: AnnotationOptions): String =
    encodeToString(options.normalizedReadings())

private fun AnnotationOptions.normalizedReadings() = copy(
    japaneseOverrides = normalizeReadingOverrides(PhoneticLanguage.JAPANESE, japaneseOverrides),
    cantoneseOverrides = normalizeReadingOverrides(PhoneticLanguage.CANTONESE, cantoneseOverrides),
)

internal fun Json.decodeArtistSplitConfig(raw: String?): ArtistSplitConfig =
    raw?.let { runCatching { decodeFromString(ArtistSplitConfigSerializer, it) }.getOrNull() }
        ?: ArtistSplitConfig()

internal fun Json.readLyricsCleanupRules(prefs: Preferences): List<TextRule> {
    val raw = prefs[SettingsPreferenceKeys.LYRICS_TAG_LINE_KEYWORDS]
    val keywords = if (raw.isNullOrBlank()) {
        SettingsDefaults.LYRICS_TAG_LINE_KEYWORDS
    } else {
        runCatching { decodeFromString<List<String>>(raw) }.getOrElse { raw.lines() }
    }
    return lyricsCleanupRules(keywords, prefs[SettingsPreferenceKeys.DISABLED_LYRICS_TAG_LINE_KEYWORDS])
}

internal fun lyricsCleanupRules(keywords: List<String>, disabled: Set<String>? = null): List<TextRule> {
    // 旧版支持在一个字符串里填写多个关键词。新版逐条编辑，保留规则内的标点。
    val values = if (disabled == null) keywords.flatMap { it.split('\n', ',', '，', ';', '；') } else keywords
    return values
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
        .map { TextRule(it, enabled = it !in disabled.orEmpty(), id = it) }
}

internal fun Json.writeLyricsCleanupRules(prefs: MutablePreferences, rules: List<TextRule>) {
    prefs[SettingsPreferenceKeys.LYRICS_TAG_LINE_KEYWORDS] = encodeToString(rules.map { it.value })
    prefs[SettingsPreferenceKeys.DISABLED_LYRICS_TAG_LINE_KEYWORDS] = rules.disabledValues()
}

internal fun decodeLyricLineOrder(raw: String?): List<LyricsLineTrack> {
    if (raw.isNullOrBlank()) return SettingsDefaults.LYRIC_LINE_ORDER
    return raw
        .split(',', '\n', ';')
        .mapNotNull { name ->
            runCatching { LyricsLineTrack.valueOf(name.trim()) }.getOrNull()
        }
        .normalizedLyricsLineOrder()
}

internal fun String?.csvToIds(): List<String> {
    return this
        ?.split(",")
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        ?.distinct()
        .orEmpty()
}

internal fun Iterable<String>.idsToCsv(): String {
    return map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
        .joinToString(",")
}
