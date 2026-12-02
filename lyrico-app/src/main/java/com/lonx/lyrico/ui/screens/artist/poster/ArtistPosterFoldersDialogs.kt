package com.lonx.lyrico.ui.screens.artist.poster


import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import com.lonx.lyrico.data.artwork.ArtistPosterFile
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine
internal class ArtistPosterFoldersDialogState(
    val folder: ArtistPosterFolder?,
    val file: ArtistPosterFile?,
    val showDeleteFile: Boolean,
    val showRenameFile: Boolean,
    val proposedName: String?,
    val renameState: TextFieldState,
    val renameStem: String,
    val fileExtension: String,
    val isEditing: Boolean,
    val showHelp: Boolean,
    val showFolderDetails: Boolean,
    val showRemoveDialog: Boolean,
)

internal class ArtistPosterFoldersDialogActions(
    val onDismissDelete: () -> Unit,
    val onDelete: (ArtistPosterFile) -> Unit,
    val onDismissRename: () -> Unit,
    val onRename: (ArtistPosterFile, String, (ArtistPosterFile) -> Unit) -> Unit,
    val onDismissHelp: () -> Unit,
    val onDismissFolderDetails: () -> Unit,
    val onDismissRemove: () -> Unit,
    val onRemoveFolder: () -> Unit,
)

@Composable
internal fun ArtistPosterFoldersDialogs(
    state: ArtistPosterFoldersDialogState,
    actions: ArtistPosterFoldersDialogActions,
) {
    if (LocalUiEngine.current == UiEngine.SALT) ArtistPosterFoldersDialogsSalt(state, actions)
    else ArtistPosterFoldersDialogsMiuix(state, actions)
}
