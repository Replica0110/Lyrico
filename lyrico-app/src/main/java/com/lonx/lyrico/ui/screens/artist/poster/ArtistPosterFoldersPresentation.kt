package com.lonx.lyrico.ui.screens.artist.poster

internal class ArtistPosterFoldersActions(
    val onBack: () -> Unit,
    val onChangeFolder: () -> Unit,
    val onRefresh: () -> Unit,
    val onFileMenu: (com.lonx.lyrico.data.artwork.ArtistPosterFile) -> Unit,
    val onCrop: (com.lonx.lyrico.data.artwork.ArtistPosterFile, android.graphics.Bitmap) -> Unit,
    val onRename: (com.lonx.lyrico.data.artwork.ArtistPosterFile) -> Unit,
    val onArtistDetails: (com.lonx.lyrico.data.artwork.ArtistPosterFile) -> Unit,
    val onPreviewSelection: (String) -> Unit,
    val onDismissPreview: () -> Unit,
    val onShowHelp: () -> Unit,
    val onShowFolderDetails: () -> Unit,
    val onRemove: () -> Unit,
)
