package com.lonx.lyrico.ui.screens.artist.poster

import androidx.compose.runtime.Composable
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.screens.artist.ArtistPosterEmbedUiState
import com.lonx.lyrico.ui.theme.LocalUiEngine


@Composable
fun ArtistPosterProgressSheet(
    state: ArtistPosterEmbedUiState,
    show: Boolean,
    title: String,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
    onCancel: () -> Unit,
    onGrantPermission: () -> Unit,
) {
    if (LocalUiEngine.current == UiEngine.SALT) {
        ArtistPosterProgressSheetSalt(state, show, title, onDismissRequest, onDismissFinished, onCancel, onGrantPermission)
    } else {
        ArtistPosterProgressSheetMiuix(state, show, title, onDismissRequest, onDismissFinished, onCancel, onGrantPermission)
    }
}
