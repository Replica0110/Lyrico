package com.lonx.lyrico.ui.screens.settings

import android.content.res.Resources
import android.os.Build
import com.lonx.lyrico.R
import com.lonx.lyrico.data.log.AppLogLevel
import com.lonx.lyrico.data.log.AppLogType
import com.lonx.lyrico.data.log.LogRetentionOption
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.settings.ArtistSeparator
import com.lonx.lyrico.data.settings.BottomBarStyle
import com.lonx.lyrico.data.settings.ThemeColor
import com.lonx.lyrico.data.settings.ThemeMode
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.search.SearchSourceTabStyle
import com.lonx.lyrico.data.text.ConversionMode
import com.lonx.lyrico.ui.components.effect.miuixFloatingBarEffects
import com.lonx.lyrico.ui.components.effect.miuixTopBarEffects
import com.lonx.lyrico.ui.components.effect.saltFloatingBarEffects
import com.lonx.lyrico.ui.components.effect.saltTopBarEffects
import com.lonx.lyrico.ui.components.pro.SponsorMethod
import com.lonx.lyrico.ui.lyrics.annotationLanguages
import com.lonx.lyrico.ui.lyrics.annotationOutputs
import com.lonx.lyrico.ui.lyrics.annotationPolicies
import com.lonx.lyrico.ui.lyrics.japaneseReadings
import com.lonx.lyrico.ui.screens.settings.appearance.AppLanguage
import com.lonx.lyrico.ui.theme.nameResId

internal val artistSeparators = listOf(
    ArtistSeparator.ENUMERATION_COMMA,
    ArtistSeparator.SLASH,
    ArtistSeparator.COMMA,
    ArtistSeparator.SEMICOLON,
)
internal val loudnessPresets = listOf(-23.0, -18.0, -14.0)
internal val timeoutPresets = listOf(5, 10, 15, 30, 60, 120)

internal fun formatLoudnessNumber(value: Double) = value.toString().removeSuffix(".0")

/** Use the same labels in choice controls and search, including platform-specific effects. */
internal fun Setting.options(
    resources: Resources,
    engine: UiEngine,
    sdk: Int = Build.VERSION.SDK_INT,
): List<String> = with(resources) {
    when (this@options) {
        Setting.Engine -> listOf(getString(R.string.ui_engine_miuix), getString(R.string.ui_engine_salt))
        Setting.Language -> AppLanguage.entries.map { getString(it.labelRes) }
        Setting.Mode -> ThemeMode.entries.map { getString(it.labelRes) }
        Setting.KeyColor -> ThemeColor.entries.map { getString(it.nameResId) }
        Setting.TopEffect -> when (engine) {
            UiEngine.MIUIX -> miuixTopBarEffects(sdk).map { getString(it.labelRes) }
            UiEngine.SALT -> saltTopBarEffects(sdk).map { getString(it.labelRes) }
        }
        Setting.BottomStyle -> BottomBarStyle.entries.map { getString(it.labelRes) }
        Setting.FloatingEffect -> when (engine) {
            UiEngine.MIUIX -> miuixFloatingBarEffects(sdk).map { getString(it.labelRes) }
            UiEngine.SALT -> saltFloatingBarEffects(sdk).map { getString(it.labelRes) }
        }
        Setting.SourceTabs -> SearchSourceTabStyle.entries.map { getString(it.labelRes) }
        Setting.LogLevel -> listOf(getString(R.string.app_log_filter_all)) + AppLogLevel.entries.map { getString(it.labelRes) }
        Setting.LogType -> listOf(getString(R.string.app_log_filter_all)) + AppLogType.entries.map { getString(it.labelRes) }
        Setting.LogRetention -> LogRetentionOption.entries.map { getString(it.labelRes) }
        Setting.Pro -> listOf(getString(R.string.sponsor_title)) + SponsorMethod.entries.map { getString(it.titleRes) }
        Setting.BatchTasks -> listOf(
            getString(R.string.batch_task_filter_type), getString(R.string.batch_task_filter_status),
            getString(R.string.batch_task_clear_title),
        )
        Setting.Logs -> listOf(getString(R.string.action_export_logs), getString(R.string.action_delete))
        Setting.Folders -> listOf(
            getString(R.string.action_add_folder), getString(R.string.action_refresh_folder),
            getString(R.string.folder_action_hide), getString(R.string.folder_action_show),
            getString(R.string.folder_action_remove), getString(R.string.cd_sort),
        )
        Setting.ArtistPosters -> listOf(
            getString(R.string.artist_poster_folder_add), getString(R.string.artist_poster_folder_change),
            getString(R.string.action_refresh_folder), getString(R.string.folder_action_remove),
            getString(R.string.artist_poster_folder_details),
        )
        Setting.RebuildArtistIndex -> listOf(getString(R.string.rebuild_artist_index_now))
        Setting.Plugins -> listOf(getString(R.string.plugin_switch_to_compact), getString(R.string.plugin_switch_to_detailed))
        Setting.ImportPlugin -> listOf(getString(R.string.plugin_import_local))
        Setting.Subscriptions -> listOf(getString(R.string.plugin_import_online), getString(R.string.plugin_subscription_refresh))
        Setting.AddSubscription -> listOf(getString(R.string.plugin_online_url))
        Setting.AddTag -> listOf(getString(R.string.custom_tag_key))
        Setting.Storage -> listOf(getString(R.string.clear_cache), getString(R.string.storage_cache_clear_selected))
        Setting.Reproduction -> Setting.entries.filter { it.section == SettingsSection.Report }.map { getString(it.title) }
        Setting.Record -> listOf(getString(R.string.log_recording_stop), getString(R.string.reproduction_restart))
        Setting.ArtistSeparator -> artistSeparators.map { it.toText() }
        Setting.LyricMode -> LyricsFormat.entries.map { getString(it.labelRes) }
        Setting.ReadingLanguage -> annotationLanguages()
        Setting.ReadingPolicy -> annotationPolicies()
        Setting.ReadingOutput -> annotationOutputs()
        Setting.JapaneseReading -> japaneseReadings()
        Setting.Conversion -> ConversionMode.entries.map { getString(it.labelRes) }
        Setting.Loudness -> loudnessPresets.map {
            getString(R.string.replay_gain_target_value, formatLoudnessNumber(it))
        } + getString(R.string.replay_gain_target_preset_custom)
        Setting.PeakMode -> listOf(getString(R.string.replay_gain_peak_mode_sample), getString(R.string.replay_gain_peak_mode_true))
        Setting.Proxy -> listOf(
            getString(R.string.network_proxy_system),
            getString(R.string.network_proxy_direct),
            getString(R.string.network_proxy_custom),
        )
        Setting.ProxyType -> listOf("HTTP", "SOCKS5")
        Setting.ConnectTimeout, Setting.ReadTimeout -> timeoutPresets.map {
            getString(R.string.network_seconds, it)
        } + getString(R.string.network_custom)
        else -> emptyList()
    }
}
