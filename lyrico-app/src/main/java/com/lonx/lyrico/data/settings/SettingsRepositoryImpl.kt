package com.lonx.lyrico.data.settings

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.withTransaction
import com.lonx.lyrico.data.batch.BatchMatchConfig
import com.lonx.lyrico.data.batch.BatchMatchConfigDefaults
import com.lonx.lyrico.data.db.LyricoDatabase
import com.lonx.lyrico.data.log.LogRetentionOption
import com.lonx.lyrico.data.lyrics.AnnotationOptions
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.LyricsLineTrack
import com.lonx.lyrico.data.lyrics.LyricsProcessingOptions
import com.lonx.lyrico.data.lyrics.LyricsRenderConfig
import com.lonx.lyrico.data.lyrics.defaultLyricsLineOrder
import com.lonx.lyrico.data.lyrics.normalizedLyricsLineOrder
import com.lonx.lyrico.data.metadata.MetadataFieldTarget
import com.lonx.lyrico.data.metadata.MetadataWriteMode
import com.lonx.lyrico.data.plugin.PluginMetadataFieldWriteRule
import com.lonx.lyrico.data.plugin.PluginSubscriptionPreference
import com.lonx.lyrico.data.plugin.SourceRuntimeConfig
import com.lonx.lyrico.data.plugin.applyPreferences
import com.lonx.lyrico.data.plugin.preferences
import com.lonx.lyrico.data.plugin.restoreSubscriptions
import com.lonx.lyrico.data.rename.CharacterMappingConfig
import com.lonx.lyrico.data.rename.CharacterMappingDefaults
import com.lonx.lyrico.data.settings.backup.SettingsBackup
import com.lonx.lyrico.data.settings.backup.SettingsBackupMapper
import com.lonx.lyrico.data.settings.backup.decodeSettingsFile
import com.lonx.lyrico.data.settings.backup.encodeSettingsFile
import com.lonx.lyrico.data.settings.backup.validate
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive


internal val Context.settingsDataStore by preferencesDataStore(
    name = "settings",
    produceMigrations = { context -> listOf(LegacySettings, LegacySettings.pluginLayout(context)) },
)

internal fun decodeArtistPosterFolder(value: String?): String? =
    runCatching { Json.decodeFromString<List<String>>(value ?: "[]") }
        .getOrDefault(emptyList())
        .firstOrNull()

internal fun encodeArtistPosterFolder(uri: String?): String =
    Json.encodeToString(listOfNotNull(uri))

object SettingsDefaults {
    const val MONET_ENABLE: Boolean = false
    val CONVERSION_MODE = ConversionMode.NONE
    const val RENAME_FORMAT = "@1 - @2"

    val LYRIC_FORMAT = LyricsFormat.VERBATIM_LRC
    val SORT_BY = SongSortBy.TITLE
    val SORT_ORDER = SortOrder.ASC
    val ALBUM_SORT_BY = AlbumSortBy.NAME
    val ALBUM_SORT_ORDER = SortOrder.ASC
    val ARTIST_SORT_BY = ArtistSortBy.NAME
    val ARTIST_SORT_ORDER = SortOrder.ASC
    const val ALBUM_GRID_COLUMNS = 2
    const val SEPARATOR = "/"
    val LYRIC_LINE_ORDER = defaultLyricsLineOrder
    const val ROMA_ENABLED = true
    const val TRANSLATION_ENABLED = true
    const val CHECK_UPDATE_ENABLED = true
    const val IGNORE_SHORT_AUDIO = true
    const val ONLY_TRANSLATION_IF_AVAILABLE = false
    const val REMOVE_EMPTY_LINES = true
    val LYRICS_TAG_LINE_KEYWORDS = LyricsProcessingOptions.defaultTagLineKeywords
    val LOG_RETENTION_OPTION = LogRetentionOption.THIRTY_DAYS
    const val REPLAY_GAIN_TARGET_LOUDNESS = -18.0
    val REPLAY_GAIN_PEAK_MODE = ReplayGainPeakMode.SAMPLE_PEAK

    val SEARCH_SOURCE_ORDER = emptyList<String>()
    val DEFAULT_ENABLED_SEARCH_SOURCES = emptySet<String>()
    const val SEARCH_PAGE_SIZE = 10
    val SEARCH_SOURCE_TAB_STYLE = SearchSourceTabStyle.ICON_AND_TEXT
    const val SHOW_ALL_SEARCH_RESULT_FIELDS = false

    val THEME_MODE = ThemeMode.AUTO
}

class SettingsRepositoryImpl(
    private val context: Context,
    appScope: CoroutineScope,
    private val database: LyricoDatabase? = null,
) : SettingsRepository {
    private val networkWrites = Mutex()
    // 本地和 WebDAV 共用，防止导出混合恢复前后的偏好、插件和语言。
    private val backupAccess = Mutex()

    // Serialize writes until the shared snapshot reflects the committed preferences.
    private suspend fun editNetworkPreferences(change: (MutablePreferences) -> Unit) {
        networkWrites.withLock {
            val saved = context.settingsDataStore.edit { change(it) }
            val expected = jsonFormatter.readNetworkSettings(saved)
            networkSettings.first { it == expected }
        }
    }

    override suspend fun updateNetworkSettings(transform: (NetworkSettings) -> NetworkSettings) {
        editNetworkPreferences { preferences ->
            val settings = transform(jsonFormatter.readNetworkSettings(preferences)).normalized()
            preferences[SettingsPreferenceKeys.NETWORK_SETTINGS] = jsonFormatter.encodeToString(settings)
        }
    }

    private val proActivatedKey = booleanPreferencesKey("pro_activated")
    override val proActivated: Flow<Boolean> = context.settingsDataStore.data.map {
        it[proActivatedKey] ?: false
    }

    override suspend fun activatePro() {
        context.settingsDataStore.edit { it[proActivatedKey] = true }
    }

    override suspend fun deactivatePro() {
        context.settingsDataStore.edit { it[proActivatedKey] = false }
    }

    private val artistPosterFoldersKey = stringPreferencesKey("artist_poster_folders")
    private val artistPosterRevisionKey = longPreferencesKey("artist_poster_revision")
    // 同一份偏好快照决定海报请求的目录和缓存版本。首个快照到达前不使用临时请求。
    override val artistPosterSettings: StateFlow<ArtistPosterSettings?> = context.settingsDataStore.data
        .distinctUntilChangedBy { it[artistPosterFoldersKey] to it[artistPosterRevisionKey] }
        .map { ArtistPosterSettings(decodeArtistPosterFolder(it[artistPosterFoldersKey]), it[artistPosterRevisionKey] ?: 0L) }
        .stateIn(appScope, SharingStarted.WhileSubscribed(5_000, replayExpirationMillis = 0), null)

    override suspend fun refreshArtistPosters() {
        context.settingsDataStore.edit {
            it[artistPosterRevisionKey] = (it[artistPosterRevisionKey] ?: 0L) + 1L
        }
    }
    // 写入、导出前的 first() 需要直接读取最新目录。
    override val artistPosterFolder: Flow<String?> = context.settingsDataStore.data
        .distinctUntilChangedBy { it[artistPosterFoldersKey] }
        .map { decodeArtistPosterFolder(it[artistPosterFoldersKey]) }

    override suspend fun setArtistPosterFolder(uri: String) {
        context.settingsDataStore.edit {
            it[artistPosterFoldersKey] = encodeArtistPosterFolder(uri)
        }
    }

    override suspend fun clearArtistPosterFolder() {
        context.settingsDataStore.edit {
            it[artistPosterFoldersKey] = encodeArtistPosterFolder(null)
        }
    }

    private val jsonFormatter = Json {
        ignoreUnknownKeys = true // 允许 JSON 中包含当前版本未知的字段
        prettyPrint = true       // 导出的 JSON 格式化，易于阅读
        encodeDefaults = true    // 即使是默认值也编码
    }

    private val backupMapper = SettingsBackupMapper(jsonFormatter)

    override val networkSettings: StateFlow<NetworkSettings?> = context.settingsDataStore.data
        .distinctUntilChangedBy { it[SettingsPreferenceKeys.NETWORK_SETTINGS] }
        .map { jsonFormatter.readNetworkSettings(it) }
        .stateIn(appScope, SharingStarted.Eagerly, null)

    override val lyricFormat: Flow<LyricsFormat>
        get() = context.settingsDataStore.data.map {
            it.readEnum(SettingsPreferenceKeys.LYRIC_FORMAT, SettingsDefaults.LYRIC_FORMAT)
        }

    override val sortInfo: Flow<SongSortInfo>
        get() = context.settingsDataStore.data.map { prefs ->
            SongSortInfo(
                prefs.readEnum(SettingsPreferenceKeys.SORT_BY, SettingsDefaults.SORT_BY),
                prefs.readEnum(SettingsPreferenceKeys.SORT_ORDER, SettingsDefaults.SORT_ORDER),
            )
        }

    override val albumSortInfo: Flow<AlbumSortInfo>
        get() = context.settingsDataStore.data.map { prefs ->
            AlbumSortInfo(
                prefs.readEnum(SettingsPreferenceKeys.ALBUM_SORT_BY, SettingsDefaults.ALBUM_SORT_BY),
                prefs.readEnum(SettingsPreferenceKeys.ALBUM_SORT_ORDER, SettingsDefaults.ALBUM_SORT_ORDER),
            )
        }

    override val artistSortInfo: Flow<ArtistSortInfo>
        get() = context.settingsDataStore.data.map { prefs ->
            ArtistSortInfo(
                prefs.readEnum(SettingsPreferenceKeys.ARTIST_SORT_BY, SettingsDefaults.ARTIST_SORT_BY),
                prefs.readEnum(SettingsPreferenceKeys.ARTIST_SORT_ORDER, SettingsDefaults.ARTIST_SORT_ORDER),
            )
        }

    override val albumGridColumns: Flow<Int>
        get() = context.settingsDataStore.data.map { it.readAlbumGridColumns() }

    override val separator: Flow<String>
        get() = context.settingsDataStore.data.map { preferences ->
            preferences[SettingsPreferenceKeys.SEPARATOR] ?: SettingsDefaults.SEPARATOR
        }

    override val romaEnabled: Flow<Boolean>
        get() = context.settingsDataStore.data.map { preferences ->
            preferences[SettingsPreferenceKeys.ROMA_ENABLED] ?: SettingsDefaults.ROMA_ENABLED
        }

    override val lyricLineOrder: Flow<List<LyricsLineTrack>>
        get() = context.settingsDataStore.data.map { preferences ->
            decodeLyricLineOrder(preferences[SettingsPreferenceKeys.LYRIC_LINE_ORDER])
        }

    override val translationEnabled: Flow<Boolean>
        get() = context.settingsDataStore.data.map { preferences ->
            preferences[SettingsPreferenceKeys.TRANSLATION_ENABLED] ?: SettingsDefaults.TRANSLATION_ENABLED
        }

    override val checkUpdateEnabled: Flow<Boolean>
        get() = context.settingsDataStore.data.map { preferences ->
            preferences[SettingsPreferenceKeys.CHECK_UPDATE_ENABLED]
                ?: SettingsDefaults.CHECK_UPDATE_ENABLED
        }

    override val lyricIndexEnabled: Flow<Boolean>
        get() = context.settingsDataStore.data.map { preferences ->
            preferences[SettingsPreferenceKeys.LYRIC_INDEX_ENABLED] ?: false
        }

    override val defaultPlayerComponent: Flow<String?>
        get() = context.settingsDataStore.data.map { it[SettingsPreferenceKeys.DEFAULT_PLAYER_COMPONENT] }

    override suspend fun saveDefaultPlayerComponent(component: String?) {
        context.settingsDataStore.edit { preferences ->
            if (component == null) preferences.remove(SettingsPreferenceKeys.DEFAULT_PLAYER_COMPONENT)
            else preferences[SettingsPreferenceKeys.DEFAULT_PLAYER_COMPONENT] = component
        }
    }

    override val ignoreShortAudio: Flow<Boolean>
        get() = context.settingsDataStore.data.map { preferences ->
            preferences[SettingsPreferenceKeys.IGNORE_SHORT_AUDIO] ?: SettingsDefaults.IGNORE_SHORT_AUDIO
        }

    override val replayGainSettings: Flow<ReplayGainSettings>
        get() = context.settingsDataStore.data.map { preferences ->
            ReplayGainSettings(
                targetLoudness = preferences[SettingsPreferenceKeys.REPLAY_GAIN_TARGET_LOUDNESS]
                    ?: SettingsDefaults.REPLAY_GAIN_TARGET_LOUDNESS,
                peakMode = preferences.readEnum(
                    SettingsPreferenceKeys.REPLAY_GAIN_PEAK_MODE,
                    SettingsDefaults.REPLAY_GAIN_PEAK_MODE,
                ),
            )
        }

    override val searchSourceOrder: Flow<List<String>>
        get() = context.settingsDataStore.data.map { preferences ->
            preferences[SettingsPreferenceKeys.SEARCH_SOURCE_ORDER].csvToIds()
        }

    override val enabledSearchSources: Flow<Set<String>>
        get() = context.settingsDataStore.data.map { preferences ->
            preferences[SettingsPreferenceKeys.ENABLED_SEARCH_SOURCES].csvToIds().toSet()
        }

    override val searchPageSize: Flow<Int>
        get() = context.settingsDataStore.data.map { it.readSearchPageSize() }

    override val searchSourceTabStyle: Flow<SearchSourceTabStyle>
        get() = context.settingsDataStore.data.map {
            it.readEnum(SettingsPreferenceKeys.SEARCH_SOURCE_TAB_STYLE, SettingsDefaults.SEARCH_SOURCE_TAB_STYLE)
        }

    override val uncheckedSearchResultFields: Flow<Set<MetadataFieldTarget>>
        get() = context.settingsDataStore.data.map { preferences ->
            preferences[SettingsPreferenceKeys.UNCHECKED_SEARCH_RESULT_FIELDS].orEmpty()
                .mapNotNull { name -> MetadataFieldTarget.entries.firstOrNull { it.name == name } }.toSet()
        }

    override suspend fun saveUncheckedSearchResultFields(fields: Set<MetadataFieldTarget>) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.UNCHECKED_SEARCH_RESULT_FIELDS] = fields.map { it.name }.toSet()
        }
    }

    override val pluginCompactMode: Flow<Boolean> = context.settingsDataStore.data
        .map { it[SettingsPreferenceKeys.PLUGIN_COMPACT_MODE] ?: false }
        .distinctUntilChanged()

    override suspend fun savePluginCompactMode(enabled: Boolean) {
        context.settingsDataStore.edit { it[SettingsPreferenceKeys.PLUGIN_COMPACT_MODE] = enabled }
    }

    override val showAllSearchResultFields: Flow<Boolean>
        get() = context.settingsDataStore.data.map { preferences ->
            preferences[SettingsPreferenceKeys.SHOW_ALL_SEARCH_RESULT_FIELDS]
                ?: SettingsDefaults.SHOW_ALL_SEARCH_RESULT_FIELDS
        }

    override val uiEngine: Flow<UiEngine>
        get() = context.settingsDataStore.data.map { preferences ->
            UiEngine.fromValue(preferences[SettingsPreferenceKeys.UI_ENGINE])
        }

    override suspend fun saveUiEngine(engine: UiEngine) {
        context.settingsDataStore.edit { it[SettingsPreferenceKeys.UI_ENGINE] = engine.value }
    }

    override val themeMode: Flow<ThemeMode>
        get() = context.settingsDataStore.data.map {
            it.readEnum(SettingsPreferenceKeys.THEME_MODE, SettingsDefaults.THEME_MODE)
        }

    override val keyColor: Flow<ThemeColor>
        get() = context.settingsDataStore.data.map { preferences ->
            ThemeColor.fromArgb(preferences[SettingsPreferenceKeys.KEY_THEME_COLOR])
        }
    override val monetEnable: Flow<Boolean>
        get() = context.settingsDataStore.data.map { preferences ->
            preferences[SettingsPreferenceKeys.MONET_ENABLE] ?: false
        }
    override val uiAppearance: Flow<UiAppearanceSettings>
        get() = context.settingsDataStore.data.map { jsonFormatter.decodeUiAppearance(it[SettingsPreferenceKeys.UI_APPEARANCE]) }

    override val conversionMode: Flow<ConversionMode>
        get() = context.settingsDataStore.data.map {
            it.readEnum(SettingsPreferenceKeys.CONVERSION_MODE, SettingsDefaults.CONVERSION_MODE)
        }

    override val onlyTranslationIfAvailable: Flow<Boolean>
        get() = context.settingsDataStore.data.map { preferences ->
            preferences[SettingsPreferenceKeys.ONLY_TRANSLATION_IF_AVAILABLE]
                ?: SettingsDefaults.ONLY_TRANSLATION_IF_AVAILABLE
        }

    override val removeEmptyLines: Flow<Boolean>
        get() = context.settingsDataStore.data.map { preferences ->
            preferences[SettingsPreferenceKeys.REMOVE_EMPTY_LINES] ?: SettingsDefaults.REMOVE_EMPTY_LINES
        }
    override val lyricsCleanupRules = context.settingsDataStore.data
        .distinctUntilChangedBy { it[SettingsPreferenceKeys.LYRICS_RULES] }
        .map { jsonFormatter.readLyricsCleanupRules(it) }
    override val lyricsTagLineKeywords = lyricsCleanupRules.map { it.enabledValues() }

    override val annotationOptions = context.settingsDataStore.data
        .distinctUntilChangedBy { it[SettingsPreferenceKeys.ANNOTATION_OPTIONS] }
        .map { jsonFormatter.decodeAnnotationOptions(it[SettingsPreferenceKeys.ANNOTATION_OPTIONS]) }

    override val logRetentionOption: Flow<LogRetentionOption>
        get() = context.settingsDataStore.data.map {
            it.readEnum(SettingsPreferenceKeys.LOG_RETENTION_OPTION, SettingsDefaults.LOG_RETENTION_OPTION)
        }

    override val renameFormat: Flow<String>
        get() = context.settingsDataStore.data.map { preferences ->
            preferences[SettingsPreferenceKeys.RENAME_FORMAT] ?: SettingsDefaults.RENAME_FORMAT
        }
    override suspend fun getLastScanTime(): Long {
        return context.settingsDataStore.data.map { preferences ->
            preferences[SettingsPreferenceKeys.LAST_SCAN_TIME] ?: 0L
        }.first()
    }

    private val baseConfigFlow =
        combine(
            lyricFormat,
            romaEnabled,
            translationEnabled,
            lyricLineOrder
        ) { format, roma, translation, lineOrder ->
            LyricsRenderConfig(
                format = format,
                showRomanization = roma,
                showTranslation = translation,
                lineOrder = lineOrder
            )
        }

    private val extraConfigFlow =
        combine(
            onlyTranslationIfAvailable,
            removeEmptyLines,
            conversionMode
        ) { onlyTranslation, removeEmptyLines, conversionMode ->
            Triple(onlyTranslation, removeEmptyLines, conversionMode)
        }

    override val lyricRenderConfigFlow =
        combine(baseConfigFlow, extraConfigFlow, annotationOptions) { base, extra, annotation ->
            base.copy(
                onlyTranslationIfAvailable = extra.first,
                removeEmptyLines = extra.second,
                conversionMode = extra.third,
                annotation = annotation
            )
        }

    private val searchDisplayConfigFlow = combine(
        searchPageSize,
        searchSourceTabStyle,
        showAllSearchResultFields
    ) { pageSize, tabStyle, showAllFields ->
        Triple(pageSize, tabStyle, showAllFields)
    }

    override val searchConfigFlow: Flow<SearchConfig> =
        combine(
            separator,
            searchSourceOrder,
            enabledSearchSources,
            searchDisplayConfigFlow
        ) { sep, order, enabled, displayConfig ->
            SearchConfig(
                separator = sep,
                searchSourceOrder = order,
                enabledSearchSources = enabled,
                searchPageSize = displayConfig.first,
                searchSourceTabStyle = displayConfig.second,
                showAllSearchResultFields = displayConfig.third
            )
        }

    override val themeConfigFlow: Flow<ThemeConfig> =
        combine(themeMode, monetEnable, keyColor) { theme, monet, keyColor ->
            ThemeConfig(
                themeMode = theme,
                monetEnable = monet,
                keyColor = keyColor
            )
        }

    override suspend fun saveOnlyTranslationIfAvailable(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.ONLY_TRANSLATION_IF_AVAILABLE] = enabled
        }
    }

    override suspend fun saveLyricDisplayMode(mode: LyricsFormat) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.LYRIC_FORMAT] = mode.name
        }
    }

    override val sourceSettingsByIdFlow: Flow<Map<String, SourceRuntimeConfig>>
        get() = context.settingsDataStore.data.map { preferences ->
            jsonFormatter.decodeSourceSettingsStore(preferences[SettingsPreferenceKeys.SOURCE_SETTINGS])
                .values
                .mapKeys { (sourceId, _) -> sourceId.toStableSourceId() }
                .mapValues { (_, values) -> SourceRuntimeConfig(values) }
        }

    override suspend fun saveSongSortBy(sortBy: SongSortBy) {
        context.settingsDataStore.edit { it[SettingsPreferenceKeys.SORT_BY] = sortBy.name }
    }

    override suspend fun saveSongSortOrder(order: SortOrder) {
        context.settingsDataStore.edit { it[SettingsPreferenceKeys.SORT_ORDER] = order.name }
    }

    override suspend fun saveArtistSortBy(sortBy: ArtistSortBy) {
        context.settingsDataStore.edit { it[SettingsPreferenceKeys.ARTIST_SORT_BY] = sortBy.name }
    }

    override suspend fun saveArtistSortOrder(order: SortOrder) {
        context.settingsDataStore.edit { it[SettingsPreferenceKeys.ARTIST_SORT_ORDER] = order.name }
    }

    override suspend fun saveAlbumSortBy(sortBy: AlbumSortBy) {
        context.settingsDataStore.edit { it[SettingsPreferenceKeys.ALBUM_SORT_BY] = sortBy.name }
    }

    override suspend fun saveAlbumSortOrder(order: SortOrder) {
        context.settingsDataStore.edit { it[SettingsPreferenceKeys.ALBUM_SORT_ORDER] = order.name }
    }

    override suspend fun saveAlbumGridColumns(columns: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.ALBUM_GRID_COLUMNS] = columns.coerceIn(ALBUM_GRID_COLUMN_RANGE)
        }
    }

    override suspend fun saveSeparator(separator: String) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.SEPARATOR] = separator
        }
    }

    override suspend fun saveRomaEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.ROMA_ENABLED] = enabled
        }
    }

    override suspend fun saveLyricLineOrder(order: List<LyricsLineTrack>) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.LYRIC_LINE_ORDER] =
                order.normalizedLyricsLineOrder().joinToString(",") { it.name }
        }
    }

    override suspend fun saveCheckUpdateEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.CHECK_UPDATE_ENABLED] = enabled
        }
    }

    override suspend fun saveTranslationEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.TRANSLATION_ENABLED] = enabled
        }
    }

    override suspend fun saveLyricIndexEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.LYRIC_INDEX_ENABLED] = enabled
        }
    }

    override suspend fun saveIgnoreShortAudio(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.IGNORE_SHORT_AUDIO] = enabled
        }
    }

    override suspend fun saveReplayGainTargetLoudness(loudness: Double) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.REPLAY_GAIN_TARGET_LOUDNESS] = loudness
        }
    }

    override suspend fun saveReplayGainPeakMode(mode: ReplayGainPeakMode) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.REPLAY_GAIN_PEAK_MODE] = mode.name
        }
    }

    override suspend fun getReplayGainSettings(): ReplayGainSettings =
        replayGainSettings.first()

    override suspend fun saveLastScanTime(time: Long) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.LAST_SCAN_TIME] = time
        }
    }

    override suspend fun saveSearchSourceOrder(sources: List<String>) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.SEARCH_SOURCE_ORDER] =
                sources.idsToCsv()
        }
    }

    override suspend fun saveEnabledSearchSources(sources: Set<String>) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.ENABLED_SEARCH_SOURCES] = sources.idsToCsv()
        }
    }

    override suspend fun saveSearchPageSize(size: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.SEARCH_PAGE_SIZE] = size
        }
    }

    override suspend fun saveSearchSourceTabStyle(style: SearchSourceTabStyle) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.SEARCH_SOURCE_TAB_STYLE] = style.name
        }
    }

    override suspend fun saveShowAllSearchResultFields(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.SHOW_ALL_SEARCH_RESULT_FIELDS] = enabled
        }
    }

    override suspend fun saveConversionMode(mode: ConversionMode) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.CONVERSION_MODE] = mode.name
        }
    }

    override suspend fun saveThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.THEME_MODE] = mode.name
        }
    }
    override suspend fun saveMonetEnable(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.MONET_ENABLE] = enabled
        }
    }

    override suspend fun updateUiAppearance(transform: (UiAppearanceSettings) -> UiAppearanceSettings) {
        context.settingsDataStore.edit { preferences ->
            val current = jsonFormatter.decodeUiAppearance(preferences[SettingsPreferenceKeys.UI_APPEARANCE])
            preferences[SettingsPreferenceKeys.UI_APPEARANCE] = jsonFormatter.encodeToString(transform(current))
        }
    }

    override suspend fun saveKeyColor(selectedKeyColor: ThemeColor) {
        context.settingsDataStore.edit { preferences ->
            if (selectedKeyColor.argb == null) {
                // 如果选了“系统默认”，直接移除保存的值
                preferences.remove(SettingsPreferenceKeys.KEY_THEME_COLOR)
            } else {
                preferences[SettingsPreferenceKeys.KEY_THEME_COLOR] = selectedKeyColor.argb
            }
        }
    }
    override suspend fun saveRemoveEmptyLines(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.REMOVE_EMPTY_LINES] = enabled
        }
    }

    override suspend fun updateLyricsCleanupRules(transform: (List<TextRule>) -> List<TextRule>) {
        context.settingsDataStore.edit { preferences ->
            val rules = jsonFormatter.readLyricsCleanupRules(preferences)
            jsonFormatter.writeLyricsCleanupRules(preferences, transform(rules))
        }
    }

    override suspend fun updateAnnotationOptions(transform: (AnnotationOptions) -> AnnotationOptions) {
        context.settingsDataStore.edit { preferences ->
            val current = jsonFormatter.decodeAnnotationOptions(preferences[SettingsPreferenceKeys.ANNOTATION_OPTIONS])
            preferences[SettingsPreferenceKeys.ANNOTATION_OPTIONS] = jsonFormatter.encodeAnnotationOptions(transform(current))
        }
    }

    override suspend fun saveLogRetentionOption(option: LogRetentionOption) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.LOG_RETENTION_OPTION] = option.name
        }
    }

    override suspend fun getLyricRenderConfig(): LyricsRenderConfig {
        val prefs = context.settingsDataStore.data.first()

        val format = prefs.readEnum(SettingsPreferenceKeys.LYRIC_FORMAT, SettingsDefaults.LYRIC_FORMAT)

        val roma = prefs[SettingsPreferenceKeys.ROMA_ENABLED] ?: SettingsDefaults.ROMA_ENABLED

        val showTranslation = prefs[SettingsPreferenceKeys.TRANSLATION_ENABLED] ?: SettingsDefaults.TRANSLATION_ENABLED

        val removeEmptyLines = prefs[SettingsPreferenceKeys.REMOVE_EMPTY_LINES] ?: SettingsDefaults.REMOVE_EMPTY_LINES
        val onlyTranslationIfAvailable = prefs[SettingsPreferenceKeys.ONLY_TRANSLATION_IF_AVAILABLE] ?: SettingsDefaults.ONLY_TRANSLATION_IF_AVAILABLE
        val conversionMode = prefs.readEnum(SettingsPreferenceKeys.CONVERSION_MODE, SettingsDefaults.CONVERSION_MODE)
        return LyricsRenderConfig(
            format = format,
            showRomanization = roma,
            removeEmptyLines = removeEmptyLines,
            showTranslation = showTranslation,
            lineOrder = decodeLyricLineOrder(prefs[SettingsPreferenceKeys.LYRIC_LINE_ORDER]),
            onlyTranslationIfAvailable = onlyTranslationIfAvailable,
            conversionMode = conversionMode,
            annotation = jsonFormatter.decodeAnnotationOptions(prefs[SettingsPreferenceKeys.ANNOTATION_OPTIONS])
        )
    }

    override suspend fun exportSettings(): ByteArray {
        val backup = backupAccess.withLock {
            val prefs = context.settingsDataStore.data.first()
            val installed = database?.sourcePluginDao()?.getAll()
            readBackup(prefs).copy(
                language = AppLanguage.current(),
                artistPosterFolder = decodeArtistPosterFolder(prefs[artistPosterFoldersKey]),
                plugins = installed?.preferences(),
                pluginNames = installed?.associate { it.id to it.customName.orEmpty() },
                subscriptions = database?.pluginSubscriptionDao()?.getSubscriptions()?.map {
                    PluginSubscriptionPreference(it.name, it.url, it.enabled)
                },
            )
        }
        backup.validate()
        return jsonFormatter.encodeSettingsFile(backup)
    }

    private fun readBackup(prefs: Preferences): SettingsBackup = backupMapper.fromPreferences(
        prefs,
        readCharacterMapping(prefs),
        readBatchMatchConfig(prefs),
        jsonFormatter.decodeArtistSplitConfig(prefs[SettingsPreferenceKeys.ARTIST_SPLIT_CONFIG]),
        readMetadataFieldWriteRules(prefs),
    )

    private fun applyBackup(changes: SettingsBackup, prefs: MutablePreferences) {
        backupMapper.restore(changes, prefs)
        changes.artistPosterFolder?.let { prefs[artistPosterFoldersKey] = encodeArtistPosterFolder(it) }
        if (changes.artistSplitConfig != null || changes.artistPosterFolder != null) {
            prefs[artistPosterRevisionKey] = (prefs[artistPosterRevisionKey] ?: 0L) + 1L
        }
    }

    override suspend fun importSettings(input: InputStream): Boolean {
        return try {
            val decoded = jsonFormatter.decodeSettingsFile(input)
            // 目录授权属于当前设备，其他设备的 URI 不能覆盖本机可用的海报目录。
            val folder = decoded.artistPosterFolder?.takeIf { uri ->
                context.contentResolver.persistedUriPermissions.any {
                    it.uri.toString() == uri && it.isReadPermission && it.isWritePermission
                }
            }
            val backup = if (folder == decoded.artistPosterFolder) decoded else decoded.copy(artistPosterFolder = null)
            backupAccess.withLock {
                currentCoroutineContext().ensureActive()
                // 开始写入后，即使退出页面也要完成 Room、偏好和应用语言的恢复。
                withContext(NonCancellable) { restoreBackup(backup) }
            }
            true
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            false
        }
    }

    private suspend fun restoreBackup(backup: SettingsBackup) {
        val hasPluginPreferences = backup.plugins != null || backup.pluginNames != null
        if (database != null && (hasPluginPreferences || backup.subscriptions != null)) {
            database.withTransaction {
                if (hasPluginPreferences) {
                    database.sourcePluginDao().applyPreferences(backup.plugins, backup.pluginNames)
                }
                backup.subscriptions?.let { database.pluginSubscriptionDao().restoreSubscriptions(it) }
                editNetworkPreferences { applyBackup(backup, it) }
            }
        } else {
            editNetworkPreferences { applyBackup(backup, it) }
        }
        // 切换应用语言可能重建 Activity，最后再应用，旧备份缺少语言时保留本机选择。
        if (backup.language != null && backup.language != AppLanguage.current()) {
            withContext(Dispatchers.Main.immediate) { backup.language.select() }
        }
    }

    private fun readCharacterMapping(prefs: Preferences): CharacterMappingConfig =
        prefs[SettingsPreferenceKeys.CHARACTER_MAPPING_CONFIG]?.let {
            runCatching { jsonFormatter.decodeFromString<CharacterMappingConfig>(it) }.getOrNull()
        } ?: CharacterMappingConfig(rules = CharacterMappingDefaults.ALL_BUILTIN_RULES)

    override val characterMappingConfig: Flow<CharacterMappingConfig>
        get() = context.settingsDataStore.data.map(::readCharacterMapping)

    override val artistSplitConfigFlow = context.settingsDataStore.data
        .distinctUntilChangedBy { it[SettingsPreferenceKeys.ARTIST_SPLIT_CONFIG] }
        .map { jsonFormatter.decodeArtistSplitConfig(it[SettingsPreferenceKeys.ARTIST_SPLIT_CONFIG]) }

    override val artistIndexRebuildPending = context.settingsDataStore.data
        .map { it[SettingsPreferenceKeys.ARTIST_INDEX_REBUILD_PENDING] ?: false }
        .distinctUntilChanged()

    private fun readBatchMatchConfig(prefs: Preferences): BatchMatchConfig =
        prefs[SettingsPreferenceKeys.BATCH_MATCH_CONFIG]?.takeIf { it.isNotBlank() }
            ?.let(::decodeBatchMatchConfig) ?: BatchMatchConfigDefaults.DEFAULT_CONFIG

    override val batchMatchConfig: Flow<BatchMatchConfig>
        get() = context.settingsDataStore.data.map(::readBatchMatchConfig)

    private fun readMetadataFieldWriteRules(prefs: Preferences): List<PluginMetadataFieldWriteRule> =
        prefs[SettingsPreferenceKeys.METADATA_FIELD_WRITE_RULES]?.takeIf { it.isNotBlank() }
            ?.let(::decodeMetadataFieldWriteRules).orEmpty()

    override val metadataFieldWriteRules: Flow<List<PluginMetadataFieldWriteRule>>
        get() = context.settingsDataStore.data.map(::readMetadataFieldWriteRules)

    override suspend fun saveCharacterMappingConfig(config: CharacterMappingConfig) {
        context.settingsDataStore.edit { preferences ->
            val configJson = jsonFormatter.encodeToString(config)
            preferences[SettingsPreferenceKeys.CHARACTER_MAPPING_CONFIG] = configJson
        }
    }

    override suspend fun saveRenameFormat(format: String) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.RENAME_FORMAT] = format
        }
    }
    override suspend fun saveBatchMatchConfig(config: BatchMatchConfig) {
        context.settingsDataStore.edit { preferences ->
            val configJson = jsonFormatter.encodeToString(config)
            preferences[SettingsPreferenceKeys.BATCH_MATCH_CONFIG] = configJson
        }
    }

    override suspend fun saveMetadataFieldWriteRules(rules: List<PluginMetadataFieldWriteRule>) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.METADATA_FIELD_WRITE_RULES] =
                jsonFormatter.encodeToString(rules)
        }
    }

    override suspend fun saveSourceSettings(sourceId: String, values: Map<String, String>) {
        context.settingsDataStore.edit { preferences ->
            val currentStore = jsonFormatter.decodeSourceSettingsStore(preferences[SettingsPreferenceKeys.SOURCE_SETTINGS])
            val newStore = currentStore.copy(
                values = currentStore.values + (sourceId.toStableSourceId() to values)
            )
            preferences[SettingsPreferenceKeys.SOURCE_SETTINGS] = jsonFormatter.encodeToString(newStore)
        }
    }

    override suspend fun updateCharacterMappingInRule(ruleId: String, charMappings: Map<String, String?>) {
        val currentConfig = characterMappingConfig.first()
        val updatedRules = currentConfig.rules.map { rule ->
            if (rule.id == ruleId) {
                rule.copy(charMappings = charMappings)
            } else rule
        }
        saveCharacterMappingConfig(currentConfig.copy(rules = updatedRules))
    }

    override suspend fun getCharacterMappingConfig(): CharacterMappingConfig {
        return characterMappingConfig.first()
    }
    override suspend fun getBatchMatchConfig(): BatchMatchConfig {
        return batchMatchConfig.first()
    }

    override suspend fun getMetadataFieldWriteRules(): List<PluginMetadataFieldWriteRule> {
        return metadataFieldWriteRules.first()
    }

    override suspend fun getSourceSettings(sourceId: String): SourceRuntimeConfig {
        return sourceSettingsByIdFlow.first()[sourceId.toStableSourceId()] ?: SourceRuntimeConfig()
    }

    override suspend fun removePluginSettings(pluginId: String) {
        val stablePluginId = pluginId.toStableSourceId()
        context.settingsDataStore.edit { preferences ->
            val currentStore = jsonFormatter.decodeSourceSettingsStore(preferences[SettingsPreferenceKeys.SOURCE_SETTINGS])
            preferences[SettingsPreferenceKeys.SOURCE_SETTINGS] = jsonFormatter.encodeToString(
                currentStore.copy(values = currentStore.values - stablePluginId)
            )
            val rules = decodeMetadataFieldWriteRules(
                preferences[SettingsPreferenceKeys.METADATA_FIELD_WRITE_RULES].orEmpty()
            )
            preferences[SettingsPreferenceKeys.METADATA_FIELD_WRITE_RULES] =
                jsonFormatter.encodeToString(rules.filterNot { it.pluginId == stablePluginId })
        }
    }

    override suspend fun updateArtistSplitConfig(transform: (ArtistSplitConfig) -> ArtistSplitConfig) {
        context.settingsDataStore.edit { preferences ->
            val current = jsonFormatter.decodeArtistSplitConfig(preferences[SettingsPreferenceKeys.ARTIST_SPLIT_CONFIG])
            val config = transform(current)
            if (config == current) return@edit
            preferences[SettingsPreferenceKeys.ARTIST_SPLIT_CONFIG] = jsonFormatter.encodeToString(config)
            preferences[SettingsPreferenceKeys.ARTIST_INDEX_REBUILD_PENDING] = true
            preferences[artistPosterRevisionKey] = (preferences[artistPosterRevisionKey] ?: 0L) + 1L
        }
    }

    override suspend fun markArtistIndexRebuilt(indexedConfig: ArtistSplitConfig) {
        context.settingsDataStore.edit { preferences ->
            // 重建期间可能再次修改规则，旧索引不能清除新规则的待重建状态。
            val current = jsonFormatter.decodeArtistSplitConfig(preferences[SettingsPreferenceKeys.ARTIST_SPLIT_CONFIG])
            preferences[SettingsPreferenceKeys.ARTIST_INDEX_REBUILD_PENDING] = current != indexedConfig
        }
    }

    override suspend fun getLibraryIndexVersion(): Int {
        return context.settingsDataStore.data.map { preferences ->
            preferences[SettingsPreferenceKeys.LIBRARY_INDEX_VERSION] ?: 0
        }.first()
    }

    override suspend fun saveLibraryIndexVersion(version: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsPreferenceKeys.LIBRARY_INDEX_VERSION] = version
        }
    }

    private fun decodeBatchMatchConfig(configJson: String): BatchMatchConfig {
        return try {
            val root = jsonFormatter.parseToJsonElement(configJson).jsonObject

            val newTargetModes = root["targetModes"]
                ?.jsonObject
                ?.mapNotNull { (targetName, modeElement) ->
                    val target = decodeMetadataFieldTarget(targetName)
                        ?: return@mapNotNull null

                    val mode = decodeMetadataWriteMode(
                        modeElement.jsonPrimitive.contentOrNull
                    ) ?: return@mapNotNull null

                    target to mode
                }
                ?.toMap()

            val legacyTargetModes = root["fields"]
                ?.jsonObject
                ?.mapNotNull { (fieldName, modeElement) ->
                    val target = legacyBatchFieldToTarget(fieldName)
                        ?: return@mapNotNull null

                    val mode = decodeMetadataWriteMode(
                        modeElement.jsonPrimitive.contentOrNull
                    ) ?: return@mapNotNull null

                    target to mode
                }
                ?.toMap()

            val defaultConfig = BatchMatchConfigDefaults.DEFAULT_CONFIG
            val decodedTargetModes = newTargetModes ?: legacyTargetModes

            BatchMatchConfig(
                targetModes = if (decodedTargetModes == null) {
                    defaultConfig.targetModes
                } else {
                    BatchMatchConfigDefaults.BATCH_MATCH_TARGETS.associateWith { target ->
                        decodedTargetModes[target] ?: MetadataWriteMode.DISABLED
                    }
                },
                concurrency = root["concurrency"]
                    ?.jsonPrimitive
                    ?.contentOrNull
                    ?.toIntOrNull()
                    ?: defaultConfig.concurrency,
                preferFileName = root["preferFileName"]
                    ?.jsonPrimitive
                    ?.contentOrNull
                    ?.toBooleanStrictOrNull()
                    ?: defaultConfig.preferFileName,
                maxSearchSources = root["maxSearchSources"]?.jsonPrimitive?.contentOrNull?.toIntOrNull(),
                selectedSourceIds = root["selectedSourceIds"]?.let {
                    jsonFormatter.decodeFromJsonElement(it)
                } ?: emptyMap()
            )
        } catch (_: Exception) {
            BatchMatchConfigDefaults.DEFAULT_CONFIG
        }
    }

    private fun decodeMetadataFieldTarget(name: String): MetadataFieldTarget? {
        return MetadataFieldTarget.entries.firstOrNull { it.name == name }
    }

    private fun decodeMetadataWriteMode(name: String?): MetadataWriteMode? {
        return name
            ?.let { value -> runCatching { MetadataWriteMode.valueOf(value) }.getOrNull() }
    }

    private fun legacyBatchFieldToTarget(fieldName: String): MetadataFieldTarget? {
        return when (fieldName) {
            "TITLE" -> MetadataFieldTarget.TITLE
            "ARTIST" -> MetadataFieldTarget.ARTIST
            "ALBUM" -> MetadataFieldTarget.ALBUM
            "GENRE" -> MetadataFieldTarget.GENRE
            "DATE" -> MetadataFieldTarget.DATE
            "TRACK_NUMBER" -> MetadataFieldTarget.TRACK_NUMBER
            "LYRICS" -> MetadataFieldTarget.LYRICS
            "COMMENT" -> MetadataFieldTarget.COMMENT
            "COVER" -> MetadataFieldTarget.COVER
            else -> null
        }
    }

    private fun decodeMetadataFieldWriteRules(raw: String): List<PluginMetadataFieldWriteRule> {
        if (raw.isBlank()) return emptyList()
        val normalizedRaw = raw.replace("\"sourceId\"", "\"pluginId\"")
        return runCatching {
            jsonFormatter.parseToJsonElement(normalizedRaw).jsonArray.mapNotNull { element ->
                runCatching {
                    jsonFormatter.decodeFromJsonElement<PluginMetadataFieldWriteRule?>(element)
                }.getOrNull()
            }
        }.getOrDefault(emptyList())
    }

    private fun String.toStableSourceId(): String {
        return trim()
    }

}
