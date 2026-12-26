package com.lonx.lyrico.ui.screens.settings

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.ramcosta.composedestinations.generated.destinations.AboutDestination
import com.ramcosta.composedestinations.generated.destinations.AnnotationSettingsDestination
import com.ramcosta.composedestinations.generated.destinations.AppLogsDestination
import com.ramcosta.composedestinations.generated.destinations.ArtistPosterFoldersDestination
import com.ramcosta.composedestinations.generated.destinations.ArtistSplitSettingsDestination
import com.ramcosta.composedestinations.generated.destinations.BatchTaskListDestination
import com.ramcosta.composedestinations.generated.destinations.EditFieldSettingsDestination
import com.ramcosta.composedestinations.generated.destinations.FolderManagerDestination
import com.ramcosta.composedestinations.generated.destinations.LyricsCleanupRulesDestination
import com.ramcosta.composedestinations.generated.destinations.OpensourceLicenceDestination
import com.ramcosta.composedestinations.generated.destinations.PluginManagerDestination
import com.ramcosta.composedestinations.generated.destinations.ProDestination
import com.ramcosta.composedestinations.generated.destinations.ProblemReproductionDestination
import com.ramcosta.composedestinations.generated.destinations.SettingsAppearanceDestination
import com.ramcosta.composedestinations.generated.destinations.SettingsDataDestination
import com.ramcosta.composedestinations.generated.destinations.SettingsDiagnosticsDestination
import com.ramcosta.composedestinations.generated.destinations.SettingsEditingDestination
import com.ramcosta.composedestinations.generated.destinations.SettingsLibraryDestination
import com.ramcosta.composedestinations.generated.destinations.SettingsNetworkDestination
import com.ramcosta.composedestinations.generated.destinations.SettingsSearchDestination
import com.ramcosta.composedestinations.generated.destinations.SettingsStorageDestination
import com.ramcosta.composedestinations.spec.Direction

/** A section belongs to the page that opens it. Resolve the parent lazily to avoid circular initialization. */
internal enum class SettingsSection(
    @param:StringRes val title: Int,
    private val parent: (() -> Setting)? = null,
) {
    Personalization(R.string.settings_section_interface_language),
    Music(R.string.settings_section_library_tags),
    Online(R.string.settings_section_online),
    DataTools(R.string.settings_section_data_maintenance),
    Help(R.string.settings_section_help),
    General(R.string.settings_section_general, { Setting.Appearance }),
    Theme(R.string.settings_section_theme, { Setting.Appearance }),
    Interface(R.string.settings_section_interface, { Setting.Appearance }),
    Folders(R.string.section_scan, { Setting.Library }),
    Artists(R.string.settings_section_artists, { Setting.Library }),
    Playback(R.string.settings_section_playback, { Setting.Library }),
    Sources(R.string.settings_section_sources, { Setting.Search }),
    Results(R.string.section_search, { Setting.Search }),
    Fields(R.string.settings_section_fields, { Setting.Editing }),
    Lyrics(R.string.settings_section_lyric_content, { Setting.Editing }),
    Processing(R.string.section_text_processing, { Setting.Editing }),
    Loudness(R.string.settings_section_loudness, { Setting.Editing }),
    Backup(R.string.section_backup, { Setting.Data }),
    Storage(R.string.settings_section_storage, { Setting.Data }),
    Connection(R.string.network_connection, { Setting.Network }),
    Updates(R.string.network_updates, { Setting.Network }),
    Diagnostics(R.string.settings_section_diagnostics, { Setting.Diagnostics }),
    Maintenance(R.string.settings_section_maintenance, { Setting.Diagnostics }),
    AppInfo(R.string.about_app_info, { Setting.About }),
    ProOptions(R.string.pro_settings, { Setting.Pro }),
    ArtistGrouping(R.string.artist_split_general_section, { Setting.ArtistSplit }),
    Separators(R.string.section_artist_separators, { Setting.ArtistSplit }),
    NoSplit(R.string.section_no_split_artists, { Setting.ArtistSplit }),
    PosterFolder(R.string.artist_poster_folders, { Setting.ArtistPosters }),
    PluginSources(R.string.plugin_manager_title, { Setting.Plugins }),
    Subscription(R.string.plugin_subscriptions_title, { Setting.Subscriptions }),
    FieldEditor(R.string.edit_field_settings_title, { Setting.EditFields }),
    Rules(R.string.non_lyrics_cleanup_rules_section, { Setting.Cleanup }),
    Annotation(R.string.annotation_generation, { Setting.Annotation }),
    Dictionaries(R.string.annotation_dictionaries, { Setting.Annotation }),
    Japanese(R.string.annotation_japanese, { Setting.Annotation }),
    Cantonese(R.string.annotation_cantonese, { Setting.Annotation }),
    LogOptions(R.string.app_log_title, { Setting.Logs }),
    Recording(R.string.reproduction_section_recording, { Setting.Reproduction }),
    Report(R.string.reproduction_section_report, { Setting.Reproduction });

    val page: Setting? get() = parent?.invoke()
}

/** Both the settings rows and the search index use these display resources and destinations. */
internal enum class Setting(
    val section: SettingsSection,
    @param:StringRes val title: Int,
    val icon: () -> ImageVector,
    val tone: PreferenceIconTone,
    @param:StringRes val summary: Int? = null,
    private val destination: ((String?) -> Direction)? = null,
) {
    Appearance(
        SettingsSection.Personalization, R.string.settings_category_appearance, LucideIcons::SwatchBook, PreferenceIconTone.Appearance,
        destination = { SettingsAppearanceDestination(target = it) },
    ),
    Library(
        SettingsSection.Music, R.string.settings_category_library, LucideIcons::LibraryBig, PreferenceIconTone.Library,
        destination = { SettingsLibraryDestination(target = it) },
    ),
    Editing(
        SettingsSection.Music, R.string.settings_category_editing, LucideIcons::Tags, PreferenceIconTone.Lyrics,
        destination = { SettingsEditingDestination(target = it) },
    ),

    Search(
        SettingsSection.Online, R.string.settings_category_search, LucideIcons::Search, PreferenceIconTone.Tools,
        destination = { SettingsSearchDestination(target = it) },
    ),
    Network(
        SettingsSection.Online, R.string.settings_category_network, LucideIcons::Globe, PreferenceIconTone.Tools,
        destination = { SettingsNetworkDestination(target = it) },
    ),

    Data(
        SettingsSection.DataTools, R.string.settings_category_data, LucideIcons::Database, PreferenceIconTone.Pink,
        destination = { SettingsDataDestination(target = it) },
    ),
    BatchTasks(
        SettingsSection.DataTools, R.string.batch_task_list_title, LucideIcons::ClipboardList, PreferenceIconTone.Library,
        destination = { BatchTaskListDestination() },
    ),
    Diagnostics(
        SettingsSection.DataTools, R.string.settings_category_diagnostics, LucideIcons::LifeBuoy, PreferenceIconTone.Appearance,
        destination = { SettingsDiagnosticsDestination(target = it) },
    ),

    Guide(SettingsSection.Help, R.string.user_guide, LucideIcons::NotebookPen, PreferenceIconTone.Library),
    About(
        SettingsSection.Help, R.string.about_title, LucideIcons::Info, PreferenceIconTone.Tools,
        destination = { AboutDestination(target = it) },
    ),

    Engine(SettingsSection.General, R.string.ui_engine, LucideIcons::SwatchBook, PreferenceIconTone.Appearance),
    Language(SettingsSection.General, R.string.app_language, LucideIcons::Languages, PreferenceIconTone.Tools),

    Mode(SettingsSection.Theme, R.string.theme_mode, LucideIcons::Moon, PreferenceIconTone.Library),
    Monet(SettingsSection.Theme, R.string.monet, LucideIcons::Palette, PreferenceIconTone.Orange),
    KeyColor(SettingsSection.Theme, R.string.key_color, LucideIcons::Pipette, PreferenceIconTone.Appearance),

    TopEffect(SettingsSection.Interface, R.string.top_bar_effect, LucideIcons::Blend, PreferenceIconTone.Lyrics),
    BottomStyle(SettingsSection.Interface, R.string.bottom_bar_style, LucideIcons::PanelBottom, PreferenceIconTone.Pink),
    FloatingEffect(
        SettingsSection.Interface, R.string.floating_bar_effect, LucideIcons::Layers, PreferenceIconTone.Tools,
    ),

    Folders(
        SettingsSection.Folders, R.string.folder_manager, LucideIcons::Folder, PreferenceIconTone.Tools,
        destination = { FolderManagerDestination() },
    ),
    AllFiles(
        SettingsSection.Folders, R.string.all_files_access_title, LucideIcons::KeyRound, PreferenceIconTone.Appearance,
        R.string.all_files_access_summary,
    ),
    ShortAudio(SettingsSection.Folders, R.string.ignore_short_audio, LucideIcons::AudioLines, PreferenceIconTone.Lyrics),
    LyricIndex(
        SettingsSection.Folders, R.string.lyric_index_title, LucideIcons::Database, PreferenceIconTone.Pink,
        R.string.lyric_index_summary,
    ),

    ArtistSplit(
        SettingsSection.Artists, R.string.artist_split_settings_title, LucideIcons::Users, PreferenceIconTone.Teal,
        R.string.artist_split_settings_summary,
        destination = { ArtistSplitSettingsDestination(target = it) },
    ),
    ArtistPosters(
        SettingsSection.Artists, R.string.artist_poster_folders, LucideIcons::Image, PreferenceIconTone.Library,
        R.string.artist_poster_folders_settings_summary,
        destination = { ArtistPosterFoldersDestination(target = it) },
    ),

    DefaultPlayer(SettingsSection.Playback, R.string.default_player, LucideIcons::Play, PreferenceIconTone.Tools),

    Plugins(
        SettingsSection.Sources, R.string.plugin_manager_title, LucideIcons::Plug, PreferenceIconTone.Appearance,
        destination = { PluginManagerDestination(target = it) },
    ),
    SourceTabs(
        SettingsSection.Sources, R.string.search_source_tab_style, LucideIcons::PanelsTopLeft, PreferenceIconTone.Tools,
    ),

    SearchLimit(
        SettingsSection.Results, R.string.search_limit, LucideIcons::ListFilter, PreferenceIconTone.Library,
        R.string.search_limit_tip,
    ),
    AllFields(
        SettingsSection.Results, R.string.show_all_search_result_fields, LucideIcons::TextSearch, PreferenceIconTone.Pink,
    ),

    EditFields(
        SettingsSection.Fields, R.string.edit_field_settings_title, LucideIcons::SlidersHorizontal, PreferenceIconTone.Orange,
        R.string.edit_field_settings_summary,
        destination = { EditFieldSettingsDestination(target = it) },
    ),
    ArtistSeparator(
        SettingsSection.Fields, R.string.artist_separator, LucideIcons::Split, PreferenceIconTone.Lyrics,
        R.string.artist_separator_hint,
    ),

    LyricMode(SettingsSection.Lyrics, R.string.lyric_mode, LucideIcons::FileMusic, PreferenceIconTone.Teal),
    Roma(SettingsSection.Lyrics, R.string.roma, LucideIcons::Type, PreferenceIconTone.Orange, R.string.roma_hint),
    Annotation(
        SettingsSection.Lyrics, R.string.annotation_title, LucideIcons::AudioLines, PreferenceIconTone.Library,
        R.string.annotation_summary,
        destination = { AnnotationSettingsDestination(target = it) },
    ),
    Translation(SettingsSection.Lyrics, R.string.translation, LucideIcons::Languages, PreferenceIconTone.Appearance),
    OnlyTranslation(
        SettingsSection.Lyrics, R.string.only_translation_if_available, LucideIcons::Captions, PreferenceIconTone.Tools,
        R.string.only_translation_if_available_hint,
    ),
    LineOrder(SettingsSection.Lyrics, R.string.lyric_line_order, LucideIcons::ArrowDownUp, PreferenceIconTone.Lyrics),

    Conversion(
        SettingsSection.Processing, R.string.conversion_mode, LucideIcons::ALargeSmall, PreferenceIconTone.Library,
        R.string.conversion_mode_hint,
    ),
    Cleanup(
        SettingsSection.Processing, R.string.non_lyrics_cleanup_rules_title, LucideIcons::FilterLyrics, PreferenceIconTone.Pink,
        R.string.non_lyrics_cleanup_rules_summary,
        destination = { LyricsCleanupRulesDestination(target = it) },
    ),
    RemoveEmpty(
        SettingsSection.Processing, R.string.remove_empty_lines, LucideIcons::RemoveLines, PreferenceIconTone.Lyrics,
        R.string.remove_empty_lines_hint,
    ),

    Loudness(
        SettingsSection.Loudness, R.string.settings_replay_gain_target_loudness, LucideIcons::Volume2, PreferenceIconTone.Teal,
    ),
    PeakMode(
        SettingsSection.Loudness, R.string.settings_replay_gain_peak_mode, LucideIcons::Activity, PreferenceIconTone.Orange,
    ),

    Export(SettingsSection.Backup, R.string.export_config, LucideIcons::FileUp, PreferenceIconTone.Appearance),
    Import(SettingsSection.Backup, R.string.import_config, LucideIcons::FileDown, PreferenceIconTone.Tools),

    Storage(
        SettingsSection.Storage, R.string.storage_cache_title, LucideIcons::Database, PreferenceIconTone.Teal,
        destination = { SettingsStorageDestination() },
    ),

    Proxy(SettingsSection.Connection, R.string.network_proxy, LucideIcons::Route, PreferenceIconTone.Teal),
    ProxyType(SettingsSection.Connection, R.string.network_proxy_type, LucideIcons::Plug, PreferenceIconTone.Pink),
    ProxyAddress(
        SettingsSection.Connection, R.string.network_proxy_address, LucideIcons::Link, PreferenceIconTone.Tools,
    ),
    ConnectTimeout(
        SettingsSection.Connection, R.string.network_connect_timeout, LucideIcons::Timing, PreferenceIconTone.Library,
    ),
    ReadTimeout(
        SettingsSection.Connection, R.string.network_read_timeout, LucideIcons::Timing, PreferenceIconTone.Appearance,
    ),

    AutoUpdate(
        SettingsSection.Updates, R.string.about_auto_check_update, LucideIcons::CloudDownload, PreferenceIconTone.Teal,
    ),
    CheckUpdate(SettingsSection.Updates, R.string.about_check_update, LucideIcons::Download, PreferenceIconTone.Orange),

    Logs(
        SettingsSection.Diagnostics, R.string.app_log_title, LucideIcons::Logs, PreferenceIconTone.Lyrics,
        R.string.app_log_summary,
        destination = { AppLogsDestination(target = it) },
    ),
    Reproduction(
        SettingsSection.Diagnostics, R.string.reproduction_title, LucideIcons::Activity, PreferenceIconTone.Tools,
        R.string.log_recording_summary,
        destination = { ProblemReproductionDestination(target = it) },
    ),

    RebuildIndexes(
        SettingsSection.Maintenance, R.string.rebuild_library_indexes, LucideIcons::RefreshCw, PreferenceIconTone.Teal,
        R.string.rebuild_library_indexes_summary,
    ),
    ResetLibrary(
        SettingsSection.Maintenance, R.string.clear_songs, LucideIcons::Database, PreferenceIconTone.Danger,
        R.string.reset_library_summary,
    ),

    AppVersion(SettingsSection.AppInfo, R.string.about_app_version, LucideIcons::Info, PreferenceIconTone.Appearance),
    Pro(
        SettingsSection.AppInfo, R.string.pro_title, LucideIcons::Crown, PreferenceIconTone.Gold,
        R.string.pro_about_summary,
        destination = { ProDestination(target = it) },
    ),
    GitHub(
        SettingsSection.AppInfo, R.string.about_project_url, LucideIcons::CodeXml, PreferenceIconTone.Tools,
        R.string.about_project_url_sub,
    ),
    Telegram(SettingsSection.AppInfo, R.string.about_telegram, LucideIcons::Send, PreferenceIconTone.Library),
    Licences(
        SettingsSection.AppInfo, R.string.title_opensource_licence, LucideIcons::Scale, PreferenceIconTone.Lyrics,
        destination = { OpensourceLicenceDestination() },
    ),

    DisablePro(SettingsSection.ProOptions, R.string.pro_disable, LucideIcons::Power, PreferenceIconTone.Danger),

    EnableArtistSplit(
        SettingsSection.ArtistGrouping, R.string.artist_split_enabled, LucideIcons::Split, PreferenceIconTone.Appearance,
        R.string.artist_split_enabled_summary,
    ),
    RebuildArtistIndex(
        SettingsSection.ArtistGrouping, R.string.rebuild_artist_index, LucideIcons::RefreshCw, PreferenceIconTone.Tools,
    ),

    AddSeparator(
        SettingsSection.Separators, R.string.add_custom_separator, LucideIcons::Plus, PreferenceIconTone.Appearance,
    ),
    ResetSeparators(
        SettingsSection.Separators, R.string.reset_to_default, LucideIcons::RotateCcw, PreferenceIconTone.Library,
    ),

    AddNoSplitArtist(
        SettingsSection.NoSplit, R.string.add_no_split_artist, LucideIcons::UserPlus, PreferenceIconTone.Library,
    ),

    PosterNaming(
        SettingsSection.PosterFolder, R.string.artist_poster_naming, LucideIcons::Image, PreferenceIconTone.Library,
    ),

    MetadataSource(
        SettingsSection.PluginSources, R.string.plugin_type_metadata, LucideIcons::Tags, PreferenceIconTone.Lyrics,
    ),
    LyricsSource(
        SettingsSection.PluginSources, R.string.plugin_type_lyrics, LucideIcons::FileMusic, PreferenceIconTone.Appearance,
    ),
    CoverSource(
        SettingsSection.PluginSources, R.string.plugin_type_cover, LucideIcons::Image, PreferenceIconTone.Library,
    ),
    ImportPlugin(
        SettingsSection.PluginSources, R.string.plugin_import_archive, LucideIcons::FileDown, PreferenceIconTone.Tools,
    ),
    CheckPlugins(
        SettingsSection.PluginSources, R.string.plugin_check_updates, LucideIcons::RefreshCw, PreferenceIconTone.Appearance,
    ),
    Subscriptions(
        SettingsSection.PluginSources, R.string.plugin_subscriptions_title, LucideIcons::Globe, PreferenceIconTone.Appearance,
        destination = { PluginManagerDestination(target = it ?: Setting.Subscriptions.name) },
    ),

    AddSubscription(
        SettingsSection.Subscription, R.string.plugin_subscription_add, LucideIcons::Plus, PreferenceIconTone.Library,
    ),

    AddTag(SettingsSection.FieldEditor, R.string.custom_tag_add_key, LucideIcons::Plus, PreferenceIconTone.Appearance),
    ResetFields(
        SettingsSection.FieldEditor, R.string.reset_to_default, LucideIcons::RotateCcw, PreferenceIconTone.Library,
    ),

    AddRule(
        SettingsSection.Rules, R.string.add_non_lyrics_cleanup_rule, LucideIcons::Plus, PreferenceIconTone.Appearance,
    ),
    ResetRules(SettingsSection.Rules, R.string.reset_to_default, LucideIcons::RotateCcw, PreferenceIconTone.Library),

    EnableAnnotation(
        SettingsSection.Annotation, R.string.annotation_enable, LucideIcons::Power, PreferenceIconTone.Teal,
        R.string.annotation_enable_summary,
    ),
    ReadingLanguage(
        SettingsSection.Annotation, R.string.annotation_language, LucideIcons::Languages, PreferenceIconTone.Appearance,
        R.string.annotation_language_summary,
    ),
    ReadingPolicy(SettingsSection.Annotation, R.string.annotation_policy, LucideIcons::ListFilter, PreferenceIconTone.Library),
    ReadingOutput(
        SettingsSection.Annotation, R.string.annotation_output, LucideIcons::Captions, PreferenceIconTone.Lyrics,
        R.string.annotation_output_summary,
    ),
    FollowWords(SettingsSection.Annotation, R.string.annotation_follow_words, LucideIcons::Timing, PreferenceIconTone.Tools),

    JapaneseDictionary(
        SettingsSection.Dictionaries, R.string.annotation_dictionary_ja, LucideIcons::LibraryBig, PreferenceIconTone.Lyrics,
    ),
    CantoneseDictionary(
        SettingsSection.Dictionaries, R.string.annotation_dictionary_yue, LucideIcons::LibraryBig, PreferenceIconTone.Teal,
    ),
    ImportDictionary(
        SettingsSection.Dictionaries, R.string.annotation_import, LucideIcons::FileDown, PreferenceIconTone.Tools,
        R.string.annotation_import_summary,
    ),
    DownloadDictionary(
        SettingsSection.Dictionaries, R.string.annotation_download, LucideIcons::CloudDownload, PreferenceIconTone.Library,
        R.string.annotation_download_summary,
    ),

    JapaneseReading(SettingsSection.Japanese, R.string.annotation_japanese_style, LucideIcons::Type, PreferenceIconTone.Orange),
    AddJapaneseReading(SettingsSection.Japanese, R.string.annotation_add_reading, LucideIcons::Plus, PreferenceIconTone.Teal),
    JyutpingTones(SettingsSection.Cantonese, R.string.annotation_tones, LucideIcons::AudioLines, PreferenceIconTone.Lyrics),
    AddCantoneseReading(SettingsSection.Cantonese, R.string.annotation_add_reading, LucideIcons::Plus, PreferenceIconTone.Teal),

    LogLevel(
        SettingsSection.LogOptions, R.string.app_log_filter_level, LucideIcons::ListFilter, PreferenceIconTone.Appearance,
    ),
    LogType(SettingsSection.LogOptions, R.string.app_log_filter_type, LucideIcons::Logs, PreferenceIconTone.Tools),
    LogRetention(
        SettingsSection.LogOptions, R.string.log_retention_title, LucideIcons::Calendar, PreferenceIconTone.Library,
        R.string.log_retention_summary,
    ),

    Record(
        SettingsSection.Recording, R.string.log_recording_start, LucideIcons::Activity, PreferenceIconTone.Tools,
        R.string.reproduction_start_hint,
    ),

    PreviewReport(
        SettingsSection.Report, R.string.reproduction_preview, LucideIcons::ClipboardList, PreferenceIconTone.Tools,
    ),
    ShareReport(SettingsSection.Report, R.string.action_share, LucideIcons::Share2, PreferenceIconTone.Tools),
    ExportReport(SettingsSection.Report, R.string.log_recording_export, LucideIcons::Download, PreferenceIconTone.Tools),
    ClearReport(SettingsSection.Report, R.string.reproduction_clear, LucideIcons::Trash, PreferenceIconTone.Danger);

    fun child(id: String?): Setting? = entries.find { it.name == id && it.section.page == this }

    fun direction(target: String? = null): Direction {
        destination?.let { return it(target) }
        val page = requireNotNull(section.page)
        return requireNotNull(page.destination)(name)
    }
}
