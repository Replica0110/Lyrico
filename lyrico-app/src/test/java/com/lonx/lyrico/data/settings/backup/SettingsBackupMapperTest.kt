package com.lonx.lyrico.data.settings.backup

import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.lonx.lyrico.data.batch.BatchMatchConfigDefaults
import com.lonx.lyrico.data.editfield.EditFieldConfigJson
import com.lonx.lyrico.data.editfield.EditFieldConfigRepository
import com.lonx.lyrico.data.lyrics.AnnotationLanguage
import com.lonx.lyrico.data.lyrics.AnnotationOptions
import com.lonx.lyrico.data.lyrics.AnnotationOutput
import com.lonx.lyrico.data.lyrics.AnnotationPolicy
import com.lonx.lyrico.data.lyrics.JapaneseReading
import com.lonx.lyrico.data.rename.CharacterMappingConfig
import com.lonx.lyrico.data.rename.CharacterMappingDefaults
import com.lonx.lyrico.data.settings.ArtistSplitConfig
import com.lonx.lyrico.data.settings.MiuixTopBarEffect
import com.lonx.lyrico.data.settings.NetworkProxyMode
import com.lonx.lyrico.data.settings.NetworkProxyType
import com.lonx.lyrico.data.settings.NetworkSettings
import com.lonx.lyrico.data.settings.PlaybackLyricsFont
import com.lonx.lyrico.data.settings.PlaybackLyricsStyle
import com.lonx.lyrico.data.settings.SaltFloatingBarEffect
import com.lonx.lyrico.data.settings.SettingsDefaults
import com.lonx.lyrico.data.settings.SettingsPreferenceKeys
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import com.lonx.lyrico.data.settings.csvToIds
import com.lonx.lyrico.data.settings.decodeAnnotationOptions
import com.lonx.lyrico.data.settings.decodeUiAppearance
import com.lonx.lyrico.data.settings.readNetworkSettings
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsBackupMapperTest {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val mapper = SettingsBackupMapper(json)

    @Test
    fun annotationOptionsAndReadingsSurviveBackupAndLegacyImport() {
        val options = AnnotationOptions(
            enabled = true,
            language = AnnotationLanguage.JAPANESE,
            policy = AnnotationPolicy.FILL,
            output = AnnotationOutput.BOTH,
            followWords = false,
            japanese = JapaneseReading.HIRAGANA,
            tones = false,
            japaneseOverrides = mapOf("宇宙" to "そら"),
            cantoneseOverrides = mapOf("銀行" to "ngan4 hong4"),
        )
        val key = SettingsPreferenceKeys.ANNOTATION_OPTIONS
        val backup = mapper.fromPreferences(
            mutablePreferencesOf(key to json.encodeToString(options)),
            CharacterMappingConfig(rules = CharacterMappingDefaults.ALL_BUILTIN_RULES),
            BatchMatchConfigDefaults.DEFAULT_CONFIG,
            ArtistSplitConfig(),
            emptyList(),
        )
        val restored = mutablePreferencesOf()
        mapper.restore(json.decodeFromString<SettingsBackup>(json.encodeToString(backup)), restored)
        assertEquals(options, json.decodeAnnotationOptions(restored[key]))
        mapper.restore(json.decodeFromString<SettingsBackup>("{}"), restored)
        assertEquals(options, json.decodeAnnotationOptions(restored[key]))
        assertFalse(json.decodeAnnotationOptions(null).enabled)
        assertFalse(json.decodeAnnotationOptions("""{"enabled":true,"output":"unknown"}""").enabled)
    }

    @Test
    fun importedAndExistingReadingsUseTheSameRulesAsTheEditor() {
        val options = AnnotationOptions(
            enabled = true,
            japaneseOverrides = mapOf(" 宇宙 " to " そら ", "日" to "hi"),
            cantoneseOverrides = mapOf("銀行" to " NGAN4   hong4 ", "行" to "hong7", "天氣" to "tin1"),
        )
        val expected = options.copy(
            japaneseOverrides = mapOf("宇宙" to "そら"),
            cantoneseOverrides = mapOf("銀行" to "ngan4 hong4"),
        )
        val restored = mutablePreferencesOf()
        mapper.restore(SettingsBackup(annotationOptions = options), restored)
        val stored = requireNotNull(restored[SettingsPreferenceKeys.ANNOTATION_OPTIONS])
        assertEquals(expected, json.decodeFromString<AnnotationOptions>(stored))
        assertEquals(expected, json.decodeAnnotationOptions(json.encodeToString(options)))
    }

    @Test
    fun networkSettingsSurviveBackupExportAndRestore() {
        val settings = NetworkSettings(17, 41, NetworkProxyMode.CUSTOM, NetworkProxyType.SOCKS, "localhost:1080")
        val prefs = mutablePreferencesOf()
        mapper.restore(json.decodeFromString<SettingsBackup>(json.encodeToString(SettingsBackup(networkSettings = settings))), prefs)
        val backup = mapper.fromPreferences(
            prefs,
            CharacterMappingConfig(rules = CharacterMappingDefaults.ALL_BUILTIN_RULES),
            BatchMatchConfigDefaults.DEFAULT_CONFIG,
            ArtistSplitConfig(),
            emptyList(),
        )
        val restored = mutablePreferencesOf()
        mapper.restore(json.decodeFromString<SettingsBackup>(json.encodeToString(backup)), restored)
        assertEquals(settings, json.readNetworkSettings(restored))
        mapper.restore(json.decodeFromString<SettingsBackup>("{}"), restored)
        assertEquals(settings, json.readNetworkSettings(restored))
    }

    @Test
    fun removedLyricsInputLimitDoesNotPreventRestoringOlderBackups() {
        val backup = json.decodeFromString<SettingsBackup>(
            """{"limit_lyrics_input_lines":true,"ui_engine":"salt"}""",
        )
        val prefs = mutablePreferencesOf()

        mapper.restore(backup, prefs)

        assertEquals("salt", prefs[SettingsPreferenceKeys.UI_ENGINE])
        assertFalse(json.encodeToString(backup).contains("limit_lyrics_input_lines"))
    }

    @Test
    fun customTagNamesSurviveBackupExportAndRestore() {
        val source = mutablePreferencesOf()
        EditFieldConfigRepository.writeConfig(
            source,
            EditFieldConfigJson(
                collapsedFields = setOf("lyrics", "tag:CATALOG_ID"),
                customTags = listOf("CATALOG_ID"),
                customTagNames = mapOf("CATALOG_ID" to "番号"),
            ).toConfig(),
        )
        source[SettingsPreferenceKeys.UNCHECKED_SEARCH_RESULT_FIELDS] = setOf("LYRICS", "COVER")
        val backup = mapper.fromPreferences(
            source,
            CharacterMappingConfig(rules = CharacterMappingDefaults.ALL_BUILTIN_RULES),
            BatchMatchConfigDefaults.DEFAULT_CONFIG,
            ArtistSplitConfig(),
            emptyList(),
        )
        val restoredPreferences = mutablePreferencesOf()
        mapper.restore(json.decodeFromString<SettingsBackup>(json.encodeToString(backup)), restoredPreferences)

        val restored = EditFieldConfigRepository.readConfig(restoredPreferences)
        assertEquals(setOf("lyrics", "tag:CATALOG_ID"), restored.collapsedFields)
        assertEquals(setOf("LYRICS", "COVER"), restoredPreferences[SettingsPreferenceKeys.UNCHECKED_SEARCH_RESULT_FIELDS])
        assertEquals(listOf("CATALOG_ID"), restored.customTags)
        assertEquals("番号", restored.customFields.single().customTagTitle)
    }

    @Test
    fun missingFieldsPreservePreferencesExceptEnabledSourcesFallback() {
        val prefs = mutablePreferencesOf(
            SettingsPreferenceKeys.UNCHECKED_SEARCH_RESULT_FIELDS to setOf("LYRICS"),
            SettingsPreferenceKeys.SEARCH_PAGE_SIZE to 37,
            SettingsPreferenceKeys.KEY_THEME_COLOR to 0xFF3482FF.toInt(),
            SettingsPreferenceKeys.ENABLED_SEARCH_SOURCES to "old-source",
        )

        mapper.restore(json.decodeFromString<SettingsBackup>("{}"), prefs)

        assertEquals(setOf("LYRICS"), prefs[SettingsPreferenceKeys.UNCHECKED_SEARCH_RESULT_FIELDS])
        assertEquals(37, prefs[SettingsPreferenceKeys.SEARCH_PAGE_SIZE])
        assertEquals(0xFF3482FF.toInt(), prefs[SettingsPreferenceKeys.KEY_THEME_COLOR])
        assertEquals(
            SettingsDefaults.DEFAULT_ENABLED_SEARCH_SOURCES.toList(),
            prefs[SettingsPreferenceKeys.ENABLED_SEARCH_SOURCES].csvToIds(),
        )
    }

    @Test
    fun partialImportKeepsValidationRemovalAndIndexInvalidation() {
        val prefs = mutablePreferencesOf(
            SettingsPreferenceKeys.REPLAY_GAIN_PEAK_MODE to "TRUE_PEAK",
            SettingsPreferenceKeys.SEARCH_SOURCE_TAB_STYLE to "ICON_AND_TEXT",
            SettingsPreferenceKeys.DEFAULT_PLAYER_COMPONENT to "old-player",
            SettingsPreferenceKeys.LIBRARY_INDEX_VERSION to 42,
        )
        val backup = SettingsBackup(
            albumGridColumns = 99,
            defaultPlayerComponent = " ",
            replayGainPeakMode = "unknown",
            searchSourceTabStyle = "unknown",
            enabledSearchSources = listOf(" plugin-a ", "plugin-a", "", "plugin-b"),
            artistSplitConfig = ArtistSplitConfig(),
            lyricsTagLineKeywords = listOf(" a,b ", "b；c", ""),
        )

        mapper.restore(backup, prefs)

        assertEquals(4, prefs[SettingsPreferenceKeys.ALBUM_GRID_COLUMNS])
        assertNull(prefs[SettingsPreferenceKeys.DEFAULT_PLAYER_COMPONENT])
        assertEquals("TRUE_PEAK", prefs[SettingsPreferenceKeys.REPLAY_GAIN_PEAK_MODE])
        assertEquals("ICON_AND_TEXT", prefs[SettingsPreferenceKeys.SEARCH_SOURCE_TAB_STYLE])
        assertEquals("plugin-a,plugin-b", prefs[SettingsPreferenceKeys.ENABLED_SEARCH_SOURCES])
        assertEquals(0, prefs[SettingsPreferenceKeys.LIBRARY_INDEX_VERSION])
        assertEquals(
            listOf("a", "b", "c"),
            json.decodeFromString<List<String>>(prefs[SettingsPreferenceKeys.LYRICS_TAG_LINE_KEYWORDS]!!),
        )
    }

    @Test
    fun legacyFieldVisibilityRestoresAndRemovesLegacyStorage() {
        val legacyVisibility = stringPreferencesKey("edit_field_visibility_overrides")
        val legacyTags = stringPreferencesKey("custom_tag_settings")
        val prefs = mutablePreferencesOf(
            legacyVisibility to """{"values":{"artist":true}}""",
            legacyTags to """{"visibleKeys":["TEST"]}""",
        )

        mapper.restore(
            json.decodeFromString<SettingsBackup>(
                """{"edit_field_visibility_overrides":{"title":false}}"""
            ),
            prefs,
        )

        val restored = EditFieldConfigRepository.readConfig(prefs)
        assertEquals(false, restored.overrides["title"])
        assertEquals(listOf("TEST"), restored.customTags)
        assertNull(prefs[legacyVisibility])
        assertNull(prefs[legacyTags])
    }

    @Test
    fun currentFieldConfigTakesPrecedenceOverLegacyVisibility() {
        val prefs = mutablePreferencesOf()
        mapper.restore(
            SettingsBackup(
                editFieldConfig = EditFieldConfigJson(overrides = mapOf("title" to true)),
                editFieldVisibilityOverrides = mapOf("title" to false),
            ),
            prefs,
        )

        assertEquals(true, EditFieldConfigRepository.readConfig(prefs).overrides["title"])
    }

    @Test
    fun exportPreservesRawThemeColorAndDoesNotEnableBlurFromMaterial() {
        val prefs = mutablePreferencesOf(
            SettingsPreferenceKeys.KEY_THEME_COLOR to 0xFF123456.toInt(),
        )

        val backup = mapper.fromPreferences(
            prefs,
            CharacterMappingConfig(rules = CharacterMappingDefaults.ALL_BUILTIN_RULES),
            BatchMatchConfigDefaults.DEFAULT_CONFIG,
            ArtistSplitConfig(),
            emptyList(),
        )

        assertEquals(0xFF123456.toInt(), backup.keyThemeColor)
        assertEquals(UiAppearanceSettings(), backup.uiAppearance)
        assertEquals(SettingsDefaults.SEARCH_SOURCE_ORDER, backup.enabledSearchSources)
    }

    @Test
    fun appearanceRoundTripsBothEngineChoices() {
        val appearance = UiAppearanceSettings(
            miuixTopBar = MiuixTopBarEffect.GLASS_BLUR,
            saltFloatingBar = SaltFloatingBarEffect.TRANSPARENT,
            playbackLyrics = PlaybackLyricsStyle(
                sizeSp = 28, bold = false, font = PlaybackLyricsFont.MONOSPACE, ruby = false, translation = false,
            ),
        )
        val prefs = mutablePreferencesOf(SettingsPreferenceKeys.UI_APPEARANCE to json.encodeToString(appearance))
        val backup = mapper.fromPreferences(
            prefs,
            CharacterMappingConfig(rules = CharacterMappingDefaults.ALL_BUILTIN_RULES),
            BatchMatchConfigDefaults.DEFAULT_CONFIG,
            ArtistSplitConfig(),
            emptyList(),
        )
        val restored = mutablePreferencesOf()
        mapper.restore(json.decodeFromString<SettingsBackup>(json.encodeToString(backup)), restored)
        assertEquals(appearance, json.decodeUiAppearance(restored[SettingsPreferenceKeys.UI_APPEARANCE]))
    }

    @Test
    fun serifSwitchRestoresAsAFontInPreferencesAndBackups() {
        for ((serif, font) in listOf(true to PlaybackLyricsFont.SERIF, false to PlaybackLyricsFont.DEFAULT)) {
            val raw = """{"playbackLyrics":{"serif":$serif,"sizeSp":24,"bold":false}}"""
            val expected = PlaybackLyricsStyle(sizeSp = 24, font = font, bold = false)
            assertEquals(expected, json.decodeUiAppearance(raw).playbackLyrics)

            val oldBackup = json.decodeFromString<SettingsBackup>("""{"ui_appearance":$raw}""")
            val preferences = mutablePreferencesOf()
            mapper.restore(oldBackup, preferences)
            val restored = requireNotNull(preferences[SettingsPreferenceKeys.UI_APPEARANCE])
            assertEquals(expected, json.decodeUiAppearance(restored).playbackLyrics)
            assertFalse(restored.contains("\"serif\""))
        }
    }

    @Test
    fun backupWithoutAppearancePreservesCurrentChoices() {
        val appearance = UiAppearanceSettings(saltFloatingBar = SaltFloatingBarEffect.BLUR)
        val prefs = mutablePreferencesOf(SettingsPreferenceKeys.UI_APPEARANCE to json.encodeToString(appearance))
        mapper.restore(json.decodeFromString<SettingsBackup>("{}"), prefs)
        assertEquals(appearance, json.decodeUiAppearance(prefs[SettingsPreferenceKeys.UI_APPEARANCE]))
    }
}
