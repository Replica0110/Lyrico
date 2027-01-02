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
import kotlin.enums.enumEntries
import kotlinx.serialization.json.Json


internal object SettingsPreferenceKeys {
    val NETWORK_SETTINGS = stringPreferencesKey(SettingPath.NETWORK_SETTINGS)
    val RENAME_FORMAT = stringPreferencesKey(SettingPath.RENAME_FORMAT)
    val REMOVE_EMPTY_LINES = booleanPreferencesKey(SettingPath.REMOVE_EMPTY_LINES)
    val LYRICS_RULES = stringPreferencesKey(SettingPath.LYRICS_RULES)
    val ANNOTATION_OPTIONS = stringPreferencesKey(SettingPath.ANNOTATION_OPTIONS)
    val LYRIC_FORMAT = stringPreferencesKey(SettingPath.LYRIC_FORMAT)
    val LAST_SCAN_TIME = longPreferencesKey("last_scan_time")
    val SORT_BY = stringPreferencesKey(SettingPath.SORT_BY)
    val SORT_ORDER = stringPreferencesKey(SettingPath.SORT_ORDER)
    val ALBUM_SORT_BY = stringPreferencesKey(SettingPath.ALBUM_SORT_BY)
    val ALBUM_SORT_ORDER = stringPreferencesKey(SettingPath.ALBUM_SORT_ORDER)
    val ARTIST_SORT_BY = stringPreferencesKey(SettingPath.ARTIST_SORT_BY)
    val ARTIST_SORT_ORDER = stringPreferencesKey(SettingPath.ARTIST_SORT_ORDER)
    val ALBUM_GRID_COLUMNS = intPreferencesKey(SettingPath.ALBUM_GRID_COLUMNS)
    val SEPARATOR = stringPreferencesKey(SettingPath.SEPARATOR)
    val LYRIC_LINE_ORDER = stringPreferencesKey(SettingPath.LYRIC_LINE_ORDER)
    val ROMA_ENABLED = booleanPreferencesKey(SettingPath.ROMA_ENABLED)
    val CHECK_UPDATE_ENABLED = booleanPreferencesKey(SettingPath.CHECK_UPDATE_ENABLED)
    val TRANSLATION_ENABLED = booleanPreferencesKey(SettingPath.TRANSLATION_ENABLED)
    val LYRIC_INDEX_ENABLED = booleanPreferencesKey(SettingPath.LYRIC_INDEX_ENABLED)
    val IGNORE_SHORT_AUDIO = booleanPreferencesKey(SettingPath.IGNORE_SHORT_AUDIO)
    val DEFAULT_PLAYER_COMPONENT = stringPreferencesKey(SettingPath.DEFAULT_PLAYER_COMPONENT)
    val SEARCH_SOURCE_ORDER = stringPreferencesKey(SettingPath.SEARCH_SOURCE_ORDER)
    val ENABLED_SEARCH_SOURCES = stringPreferencesKey(SettingPath.ENABLED_SEARCH_SOURCES)
    val SEARCH_PAGE_SIZE = intPreferencesKey(SettingPath.SEARCH_PAGE_SIZE)
    val SEARCH_SOURCE_TAB_STYLE = stringPreferencesKey(SettingPath.SEARCH_SOURCE_TAB_STYLE)
    val UNCHECKED_SEARCH_RESULT_FIELDS = stringSetPreferencesKey(SettingPath.UNCHECKED_SEARCH_RESULT_FIELDS)
    val SHOW_ALL_SEARCH_RESULT_FIELDS = booleanPreferencesKey(SettingPath.SHOW_ALL_SEARCH_RESULT_FIELDS)
    val THEME_MODE = stringPreferencesKey(SettingPath.THEME_MODE)
    val UI_ENGINE = stringPreferencesKey(SettingPath.UI_ENGINE)
    val MONET_ENABLE = booleanPreferencesKey(SettingPath.MONET_ENABLE)
    val UI_APPEARANCE = stringPreferencesKey(SettingPath.UI_APPEARANCE)

    val KEY_THEME_COLOR = intPreferencesKey(SettingPath.KEY_THEME_COLOR)
    val ONLY_TRANSLATION_IF_AVAILABLE = booleanPreferencesKey(SettingPath.ONLY_TRANSLATION_IF_AVAILABLE)
    val CHARACTER_MAPPING_CONFIG = stringPreferencesKey(SettingPath.CHARACTER_MAPPING_CONFIG)
    val BATCH_MATCH_CONFIG = stringPreferencesKey(SettingPath.BATCH_MATCH_CONFIG)
    val METADATA_FIELD_WRITE_RULES = stringPreferencesKey(SettingPath.METADATA_FIELD_WRITE_RULES)
    val SOURCE_SETTINGS = stringPreferencesKey(SettingPath.SOURCE_SETTINGS)
    val PLUGIN_COMPACT_MODE = booleanPreferencesKey(SettingPath.PLUGIN_COMPACT_MODE)
    val CONVERSION_MODE = stringPreferencesKey(SettingPath.CONVERSION_MODE)
    val LOG_RETENTION_OPTION = stringPreferencesKey(SettingPath.LOG_RETENTION_OPTION)
    val ARTIST_SPLIT_CONFIG = stringPreferencesKey(SettingPath.ARTIST_SPLIT_CONFIG)
    val ARTIST_INDEX_REBUILD_PENDING = booleanPreferencesKey("artist_index_rebuild_pending")
    val LIBRARY_INDEX_VERSION = intPreferencesKey("library_index_version")
    val REPLAY_GAIN_TARGET_LOUDNESS = doublePreferencesKey(SettingPath.REPLAY_GAIN_TARGET_LOUDNESS)
    val REPLAY_GAIN_PEAK_MODE = stringPreferencesKey(SettingPath.REPLAY_GAIN_PEAK_MODE)
}

internal fun Json.decodeUiAppearance(raw: String?): UiAppearanceSettings =
    raw?.let { runCatching { decodeFromString<UiAppearanceSettings>(it) }.getOrNull() }
        ?: UiAppearanceSettings()

// 按应用实际使用的值导出，旧偏好中的失效选项不能让整份备份无法恢复。
internal inline fun <reified E : Enum<E>> Preferences.readEnum(key: Preferences.Key<String>, default: E): E {
    val name = this[key] ?: return default
    return enumEntries<E>().firstOrNull { it.name == name } ?: default
}

internal fun Preferences.readAlbumGridColumns(): Int =
    (this[SettingsPreferenceKeys.ALBUM_GRID_COLUMNS] ?: SettingsDefaults.ALBUM_GRID_COLUMNS)
        .coerceIn(ALBUM_GRID_COLUMN_RANGE)

internal fun Preferences.readSearchPageSize(): Int =
    this[SettingsPreferenceKeys.SEARCH_PAGE_SIZE]?.takeIf { it > 0 } ?: SettingsDefaults.SEARCH_PAGE_SIZE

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
    raw?.let { runCatching { decodeFromString<ArtistSplitConfig>(it) }.getOrNull() }
        ?: ArtistSplitConfig()

internal fun Json.readLyricsCleanupRules(prefs: Preferences): List<TextRule> =
    prefs[SettingsPreferenceKeys.LYRICS_RULES]?.let {
        runCatching { decodeFromString<List<TextRule>>(it) }.getOrNull()
    } ?: SettingsDefaults.LYRICS_TAG_LINE_KEYWORDS.map { TextRule(it, id = it) }

internal fun Json.writeLyricsCleanupRules(prefs: MutablePreferences, rules: List<TextRule>) {
    prefs[SettingsPreferenceKeys.LYRICS_RULES] = encodeToString(rules)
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
