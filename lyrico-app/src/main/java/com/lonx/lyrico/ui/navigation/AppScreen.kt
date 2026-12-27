package com.lonx.lyrico.ui.navigation

import androidx.compose.runtime.Composable
import com.lonx.lyrico.ui.screens.about.AboutScreen
import com.lonx.lyrico.ui.screens.album.AlbumDetailScreen
import com.lonx.lyrico.ui.screens.artist.ArtistDetailScreen
import com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterFoldersScreen
import com.lonx.lyrico.ui.screens.batch.BatchEditScreen
import com.lonx.lyrico.ui.screens.batch.BatchRenameScreen
import com.lonx.lyrico.ui.screens.batch.BatchTaskDetailScreen
import com.lonx.lyrico.ui.screens.batch.BatchTaskListScreen
import com.lonx.lyrico.ui.screens.batch.CharacterMappingScreen
import com.lonx.lyrico.ui.screens.diagnostics.ProblemReproductionScreen
import com.lonx.lyrico.ui.screens.edit.EditMetadataScreen
import com.lonx.lyrico.ui.screens.field.FieldSongsScreen
import com.lonx.lyrico.ui.screens.folder.FolderManagerScreen
import com.lonx.lyrico.ui.screens.library.LibraryHomeScreen
import com.lonx.lyrico.ui.screens.license.OpenSourceLicenceScreen
import com.lonx.lyrico.ui.screens.log.AppLogScreen
import com.lonx.lyrico.ui.screens.plugin.PluginConfigScreen
import com.lonx.lyrico.ui.screens.plugin.PluginManagerScreen
import com.lonx.lyrico.ui.screens.pro.ProScreen
import com.lonx.lyrico.ui.screens.search.LocalSearchScreen
import com.lonx.lyrico.ui.screens.search.SearchCoverScreen
import com.lonx.lyrico.ui.screens.search.SearchLyricsScreen
import com.lonx.lyrico.ui.screens.search.SearchResultsScreen
import com.lonx.lyrico.ui.screens.settings.SettingsScreen
import com.lonx.lyrico.ui.screens.settings.appearance.AppearanceSettingsScreen
import com.lonx.lyrico.ui.screens.settings.data.DataSettingsScreen
import com.lonx.lyrico.ui.screens.settings.diagnostics.DiagnosticsSettingsScreen
import com.lonx.lyrico.ui.screens.settings.editing.AnnotationSettingsScreen
import com.lonx.lyrico.ui.screens.settings.editing.EditFieldSettingsScreen
import com.lonx.lyrico.ui.screens.settings.editing.LyricsCleanupRulesScreen
import com.lonx.lyrico.ui.screens.settings.editing.TagEditingSettingsScreen
import com.lonx.lyrico.ui.screens.settings.library.ArtistSplitSettingsScreen
import com.lonx.lyrico.ui.screens.settings.library.LibrarySettingsScreen
import com.lonx.lyrico.ui.screens.settings.network.NetworkSettingsScreen
import com.lonx.lyrico.ui.screens.settings.search.SearchSettingsScreen
import com.lonx.lyrico.ui.screens.settings.storage.StorageSettingsScreen

@Composable
internal fun AppScreen(destination: AppDestination, navigator: AppNavigator) {
    when (destination) {
        LibraryHomeDestination -> LibraryHomeScreen(navigator)
        is ArtistDetailDestination -> ArtistDetailScreen(navigator = navigator, artistId = destination.artistId)
        is AlbumDetailDestination -> AlbumDetailScreen(navigator = navigator, albumId = destination.albumId)
        LocalSearchDestination -> LocalSearchScreen(navigator)
        is EditMetadataDestination -> EditMetadataScreen(
            navigator = navigator,
            songFileUri = destination.songFileUri,
            externalEditRequestId = destination.externalEditRequestId,
        )
        is SearchResultsDestination -> SearchResultsScreen(
            navigator = navigator,
            keyword = destination.keyword,
            songLanguage = destination.songLanguage,
        )
        is SearchLyricsDestination -> SearchLyricsScreen(
            navigator = navigator,
            title = destination.title,
            artist = destination.artist,
            album = destination.album,
            date = destination.date,
            songLanguage = destination.songLanguage,
        )
        is SearchCoverDestination -> SearchCoverScreen(navigator = navigator, keyword = destination.keyword)
        BatchEditDestination -> BatchEditScreen(navigator)
        BatchRenameDestination -> BatchRenameScreen(navigator)
        CharacterMappingDestination -> CharacterMappingScreen(navigator)
        BatchTaskListDestination -> BatchTaskListScreen(navigator)
        is BatchTaskDetailDestination -> BatchTaskDetailScreen(
            navigator = navigator,
            taskId = destination.taskId,
        )
        is FieldSongsDestination -> FieldSongsScreen(
            navigator = navigator,
            fieldCode = destination.fieldCode,
            component = destination.component,
        )
        FolderManagerDestination -> FolderManagerScreen(navigator)
        is ArtistPosterFoldersDestination -> ArtistPosterFoldersScreen(
            navigator = navigator,
            target = destination.target,
        )
        SettingsDestination -> SettingsScreen(navigator)
        is SettingsAppearanceDestination -> AppearanceSettingsScreen(
            navigator = navigator,
            target = destination.target,
        )
        is SettingsLibraryDestination -> LibrarySettingsScreen(
            navigator = navigator,
            target = destination.target,
        )
        is ArtistSplitSettingsDestination -> ArtistSplitSettingsScreen(
            navigator = navigator,
            target = destination.target,
        )
        is SettingsEditingDestination -> TagEditingSettingsScreen(
            navigator = navigator,
            target = destination.target,
        )
        is EditFieldSettingsDestination -> EditFieldSettingsScreen(
            navigator = navigator,
            target = destination.target,
        )
        is AnnotationSettingsDestination -> AnnotationSettingsScreen(
            navigator = navigator,
            target = destination.target,
        )
        is LyricsCleanupRulesDestination -> LyricsCleanupRulesScreen(
            navigator = navigator,
            target = destination.target,
        )
        is SettingsSearchDestination -> SearchSettingsScreen(navigator = navigator, target = destination.target)
        is PluginManagerDestination -> PluginManagerScreen(navigator = navigator, target = destination.target)
        is PluginConfigDestination -> PluginConfigScreen(navigator = navigator, pluginId = destination.pluginId)
        is SettingsNetworkDestination -> NetworkSettingsScreen(
            navigator = navigator,
            target = destination.target,
        )
        is SettingsDataDestination -> DataSettingsScreen(navigator = navigator, target = destination.target)
        SettingsStorageDestination -> StorageSettingsScreen(navigator)
        is SettingsDiagnosticsDestination -> DiagnosticsSettingsScreen(
            navigator = navigator,
            target = destination.target,
        )
        is AppLogsDestination -> AppLogScreen(navigator = navigator, target = destination.target)
        is ProblemReproductionDestination -> ProblemReproductionScreen(
            navigator = navigator,
            target = destination.target,
        )
        is AboutDestination -> AboutScreen(navigator = navigator, target = destination.target)
        is ProDestination -> ProScreen(navigator = navigator, target = destination.target)
        OpenSourceLicenceDestination -> OpenSourceLicenceScreen(navigator)
    }
}
