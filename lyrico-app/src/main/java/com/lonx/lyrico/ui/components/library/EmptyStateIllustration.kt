package com.lonx.lyrico.ui.components.library

import androidx.compose.runtime.Composable
import com.lonx.lyrico.ui.components.library.illustration.AlbumsIllustration
import com.lonx.lyrico.ui.components.library.illustration.ArtistsIllustration
import com.lonx.lyrico.ui.components.library.illustration.CoverIllustration
import com.lonx.lyrico.ui.components.library.illustration.FoldersIllustration
import com.lonx.lyrico.ui.components.library.illustration.ListIllustration
import com.lonx.lyrico.ui.components.library.illustration.LogsIllustration
import com.lonx.lyrico.ui.components.library.illustration.LyricsIllustration
import com.lonx.lyrico.ui.components.library.illustration.PluginsIllustration
import com.lonx.lyrico.ui.components.library.illustration.SearchIllustration
import com.lonx.lyrico.ui.components.library.illustration.SongsIllustration
import com.lonx.lyrico.ui.components.library.illustration.TasksIllustration

enum class EmptyStateKind {
    List, Songs, Albums, Artists, Folders, Search, Cover, Lyrics, Plugins, Tasks, Logs,
}

@Composable
internal fun EmptyStateIllustration(kind: EmptyStateKind, compact: Boolean) {
    when (kind) {
        EmptyStateKind.List -> ListIllustration(compact)
        EmptyStateKind.Songs -> SongsIllustration(compact)
        EmptyStateKind.Albums -> AlbumsIllustration(compact)
        EmptyStateKind.Artists -> ArtistsIllustration(compact)
        EmptyStateKind.Folders -> FoldersIllustration(compact)
        EmptyStateKind.Search -> SearchIllustration(compact)
        EmptyStateKind.Cover -> CoverIllustration(compact)
        EmptyStateKind.Lyrics -> LyricsIllustration(compact)
        EmptyStateKind.Plugins -> PluginsIllustration(compact)
        EmptyStateKind.Tasks -> TasksIllustration(compact)
        EmptyStateKind.Logs -> LogsIllustration(compact)
    }
}
