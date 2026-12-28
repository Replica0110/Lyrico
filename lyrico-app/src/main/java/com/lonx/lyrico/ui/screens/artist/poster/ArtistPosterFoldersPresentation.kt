package com.lonx.lyrico.ui.screens.artist.poster

internal class ArtistPosterFoldersActions(
    val onBack: () -> Unit,
    val onChangeFolder: () -> Unit,
    val onRefresh: () -> Unit,
    val onFileMenu: (com.lonx.lyrico.data.artwork.ArtistPosterFile) -> Unit,
    val onShowHelp: () -> Unit,
    val onShowFolderDetails: () -> Unit,
    val onRemove: () -> Unit,
)
