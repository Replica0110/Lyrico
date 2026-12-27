package com.lonx.lyrico.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
internal sealed interface AppDestination

/** 同一返回栈内，每种实现此接口的路由只保留一页。参数相同复用原页，参数变化时替换。 */
@Serializable
internal sealed interface SingleInstanceDestination : AppDestination

@Serializable
internal data object LibraryHomeDestination : AppDestination

@Serializable
internal data class ArtistDetailDestination(val artistId: Long) : SingleInstanceDestination

@Serializable
internal data class AlbumDetailDestination(val albumId: Long) : SingleInstanceDestination

@Serializable
internal data object LocalSearchDestination : AppDestination

@Serializable
internal data class EditMetadataDestination(
    val songFileUri: String,
    val externalEditRequestId: Long? = null,
) : AppDestination

@Serializable
internal data class SearchResultsDestination(
    val keyword: String?,
    val songLanguage: String? = null,
) : AppDestination

@Serializable
internal data class SearchLyricsDestination(
    val title: String,
    val artist: String,
    val album: String,
    val date: String,
    val songLanguage: String? = null,
) : AppDestination

@Serializable
internal data class SearchCoverDestination(val keyword: String?) : AppDestination

@Serializable
internal data object BatchEditDestination : AppDestination

@Serializable
internal data object BatchRenameDestination : AppDestination

@Serializable
internal data object CharacterMappingDestination : AppDestination

@Serializable
internal data object BatchTaskListDestination : AppDestination

@Serializable
internal data class BatchTaskDetailDestination(val taskId: String) : AppDestination

@Serializable
internal data class FieldSongsDestination(
    val fieldCode: String,
    val component: Boolean = false,
) : AppDestination

@Serializable
internal data object FolderManagerDestination : AppDestination

@Serializable
internal data class ArtistPosterFoldersDestination(val target: String? = null) : AppDestination

@Serializable
internal data object SettingsDestination : AppDestination

@Serializable
internal data class SettingsAppearanceDestination(val target: String? = null) : AppDestination

@Serializable
internal data class SettingsLibraryDestination(val target: String? = null) : AppDestination

@Serializable
internal data class ArtistSplitSettingsDestination(val target: String? = null) : AppDestination

@Serializable
internal data class SettingsEditingDestination(val target: String? = null) : AppDestination

@Serializable
internal data class EditFieldSettingsDestination(val target: String? = null) : AppDestination

@Serializable
internal data class AnnotationSettingsDestination(val target: String? = null) : AppDestination

@Serializable
internal data class LyricsCleanupRulesDestination(val target: String? = null) : AppDestination

@Serializable
internal data class SettingsSearchDestination(val target: String? = null) : AppDestination

@Serializable
internal data class PluginManagerDestination(val target: String? = null) : AppDestination

@Serializable
internal data class PluginConfigDestination(val pluginId: String) : AppDestination

@Serializable
internal data class SettingsNetworkDestination(val target: String? = null) : AppDestination

@Serializable
internal data class SettingsDataDestination(val target: String? = null) : AppDestination

@Serializable
internal data object SettingsStorageDestination : AppDestination

@Serializable
internal data class SettingsDiagnosticsDestination(val target: String? = null) : AppDestination

@Serializable
internal data class AppLogsDestination(val target: String? = null) : AppDestination

@Serializable
internal data class ProblemReproductionDestination(val target: String? = null) : AppDestination

@Serializable
internal data class AboutDestination(val target: String? = null) : AppDestination

@Serializable
internal data class ProDestination(val target: String? = null) : AppDestination

@Serializable
internal data object OpenSourceLicenceDestination : AppDestination
