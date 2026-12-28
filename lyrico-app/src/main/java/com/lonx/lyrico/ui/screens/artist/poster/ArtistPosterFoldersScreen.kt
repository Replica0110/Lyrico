package com.lonx.lyrico.ui.screens.artist.poster

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.artwork.ArtistPosterFile
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.crop.ImageCropperSheet
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.navigation.AppNavigator
import com.lonx.lyrico.ui.navigation.ArtistDetailDestination
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.theme.LocalUiEngine
import org.koin.androidx.compose.koinViewModel

@Composable
internal fun ArtistPosterFoldersScreen(navigator: AppNavigator, target: String? = null) {
    val viewModel: ArtistPosterFoldersViewModel = koinViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val messages = LocalTopMessages.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            try {
                context.contentResolver.takePersistableUriPermission(it, flags)
            } catch (e: SecurityException) {
                e.printStackTrace()
            }
            viewModel.addFolder(it)
        }
    }
    var showRemoveDialog by rememberSaveable { mutableStateOf(false) }
    var showHelp by rememberSaveable { mutableStateOf(target == Setting.PosterNaming.name) }
    var showFolderDetails by rememberSaveable { mutableStateOf(false) }
    var actionFile by remember { mutableStateOf<ArtistPosterFile?>(null) }
    var showFileMenu by remember { mutableStateOf(false) }
    var showDeleteFile by remember { mutableStateOf(false) }
    var cropFile by remember { mutableStateOf<ArtistPosterFile?>(null) }
    var cropBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var showCrop by remember { mutableStateOf(false) }
    LaunchedEffect(state.operationMessage) {
        state.operationMessage?.let { messages.show(it, MessageKind.Error) }
        viewModel.clearOperationMessage()
    }

    val actions = ArtistPosterFoldersActions(
        onBack = { navigator.back() },
        onChangeFolder = { picker.launch(null) },
        onRefresh = viewModel::refresh,
        onFileMenu = { actionFile = it; showFileMenu = true },
        onShowHelp = { showHelp = true },
        onShowFolderDetails = { showFolderDetails = true },
        onRemove = { showRemoveDialog = true },
    )
    if (LocalUiEngine.current == UiEngine.SALT) {
        ArtistPosterFoldersPageSalt(state, actions)
    } else {
        ArtistPosterFoldersPageMiuix(state, actions)
    }

    ArtistPosterFileMenu(
        state = state,
        file = actionFile,
        show = showFileMenu,
        onDismissRequest = { showFileMenu = false },
        onArtistDetails = { navigator.navigate(ArtistDetailDestination(artistId = it)) },
        onRename = viewModel::renameFile,
        onDeleteRequest = { showDeleteFile = true },
        onCropRequest = { file ->
            cropFile = file
            viewModel.readBitmap(file) { bitmap -> cropBitmap = bitmap; showCrop = true }
        },
        onCrop = viewModel::cropFile,
    )
    val dialogState = ArtistPosterFoldersDialogState(
        folder = state.folder,
        file = actionFile,
        showDeleteFile = showDeleteFile,
        showHelp = showHelp,
        showFolderDetails = showFolderDetails,
        showRemoveDialog = showRemoveDialog,
    )
    val dialogActions = ArtistPosterFoldersDialogActions(
        onDismissDelete = { showDeleteFile = false },
        onDelete = { viewModel.deleteFile(it); showDeleteFile = false },
        onDismissHelp = { showHelp = false },
        onDismissFolderDetails = { showFolderDetails = false },
        onDismissRemove = { showRemoveDialog = false },
        onRemoveFolder = { viewModel.removeFolder(); showRemoveDialog = false },
    )
    ArtistPosterFoldersDialogs(dialogState, dialogActions)
    ImageCropperSheet(
        show = showCrop,
        bitmap = cropBitmap,
        title = stringResource(R.string.label_crop_artist_image),
        onCrop = { bitmap -> cropFile?.let { viewModel.cropFile(it, bitmap) } },
        onDismissRequest = { showCrop = false },
        onDismissFinished = { if (!showCrop) { cropBitmap = null; cropFile = null } },
    )
}
