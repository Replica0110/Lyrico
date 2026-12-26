package com.lonx.lyrico.ui.screens.artist.poster

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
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
import com.lonx.lyrico.domain.poster.PosterFileEditNames
import com.lonx.lyrico.ui.components.crop.ImageCropperSheet
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.components.sheet.ItemMenuAction
import com.lonx.lyrico.ui.components.sheet.ItemMenuBottomSheet
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.ArtistDetailDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.androidx.compose.koinViewModel

@Composable
@Destination<RootGraph>(route = "artist_poster_folders")
fun ArtistPosterFoldersScreen(navigator: DestinationsNavigator, target: String? = null) {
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
    var previewUri by remember(state.folder?.uri) { mutableStateOf<String?>(null) }
    var showDeleteFile by remember { mutableStateOf(false) }
    var showRenameFile by remember { mutableStateOf(false) }
    val renameState = rememberTextFieldState()
    val renameStem = renameState.text.toString()
    var cropFile by remember { mutableStateOf<ArtistPosterFile?>(null) }
    var cropBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var showCrop by remember { mutableStateOf(false) }
    LaunchedEffect(state.operationMessage) {
        state.operationMessage?.let { messages.show(it, MessageKind.Error) }
        viewModel.clearOperationMessage()
    }

    val actions = ArtistPosterFoldersActions(
        onBack = { navigator.navigateUp() },
        onChangeFolder = { picker.launch(null) },
        onRefresh = viewModel::refresh,
        onFileMenu = { previewUri = null; actionFile = it; showFileMenu = true },
        onCrop = viewModel::cropFile,
        onRename = { target ->
            actionFile = target
            renameState.setTextAndPlaceCursorAtEnd(target.name.substringBeforeLast('.'))
            showRenameFile = true
        },
        onArtistDetails = { target ->
            target.artistId?.let { navigator.navigate(ArtistDetailDestination(artistId = it)) }
        },
        onPreviewSelection = { previewUri = it },
        onDismissPreview = { previewUri = null },
        onShowHelp = { showHelp = true },
        onShowFolderDetails = { showFolderDetails = true },
        onRemove = { showRemoveDialog = true },
    )
    if (LocalUiEngine.current == UiEngine.SALT) {
        ArtistPosterFoldersPageSalt(state, previewUri, actions)
    } else {
        ArtistPosterFoldersPageMiuix(state, previewUri, actions)
    }

    val file = actionFile
    ItemMenuBottomSheet(
        show = showFileMenu,
        label = file?.name.orEmpty(),
        enableNestedScroll = false,
        onDismissRequest = { showFileMenu = false },
    ) {
        ItemMenuAction(
            icon = LucideIcons.Image,
            tone = PreferenceIconTone.Teal,
            title = stringResource(R.string.poster_view_artwork),
            enabled = file != null && !state.isEditing,
            onClick = { showFileMenu = false; previewUri = file?.uri },
        )
        ItemMenuAction(
            icon = LucideIcons.Users,
            tone = PreferenceIconTone.Orange,
            title = stringResource(R.string.poster_artist_details),
            summary = if (file?.artistId == null) stringResource(R.string.poster_artist_unmatched) else null,
            enabled = file?.artistId != null && !state.isLoading && !state.isEditing,
            onClick = {
                file?.artistId?.let { artistId ->
                    showFileMenu = false
                    navigator.navigate(ArtistDetailDestination(artistId = artistId))
                }
            },
        )
        ItemMenuAction(
            icon = LucideIcons.Pencil,
            tone = PreferenceIconTone.Appearance,
            title = stringResource(R.string.action_rename),
            enabled = !state.isEditing,
            onClick = {
                renameState.setTextAndPlaceCursorAtEnd(file?.name?.substringBeforeLast('.').orEmpty())
                showFileMenu = false
                showRenameFile = true
            },
        )
        if (file?.name?.substringAfterLast('.')?.lowercase() in listOf("jpg", "jpeg", "png", "webp")) {
            ItemMenuAction(
                icon = LucideIcons.Crop,
                tone = PreferenceIconTone.Tools,
                title = stringResource(R.string.label_crop_artist_image),
                enabled = !state.isEditing,
                onClick = {
                    showFileMenu = false
                    cropFile = file
                    file?.let { viewModel.readBitmap(it) { bitmap -> cropBitmap = bitmap; showCrop = true } }
                },
            )
        }
        ItemMenuAction(
            icon = LucideIcons.Trash,
            tone = PreferenceIconTone.Danger,
            title = stringResource(R.string.action_delete),
            enabled = !state.isEditing,
            onClick = { showFileMenu = false; showDeleteFile = true },
        )
    }
    val proposedName = file?.let { target ->
        PosterFileEditNames.rename(
            target.name,
            renameStem,
            state.folder?.posters.orEmpty().filter { it.uri != target.uri }.map { it.name },
        )
    }
    val fileExtension = file?.name?.substringAfterLast('.')
        ?.takeIf { it.isNotEmpty() && it != file.name }.orEmpty()
    val dialogState = ArtistPosterFoldersDialogState(
        folder = state.folder,
        file = file,
        showDeleteFile = showDeleteFile,
        showRenameFile = showRenameFile,
        proposedName = proposedName,
        renameState = renameState,
        renameStem = renameStem,
        fileExtension = fileExtension,
        isEditing = state.isEditing,
        showHelp = showHelp,
        showFolderDetails = showFolderDetails,
        showRemoveDialog = showRemoveDialog,
    )
    val dialogActions = ArtistPosterFoldersDialogActions(
        onDismissDelete = { showDeleteFile = false },
        onDelete = { viewModel.deleteFile(it); showDeleteFile = false },
        onDismissRename = { showRenameFile = false },
        onRename = { target, stem, onRenamed ->
            viewModel.renameFile(target, stem) { renamed ->
                actionFile = renamed
                if (previewUri == target.uri) previewUri = renamed.uri
                onRenamed(renamed)
            }
        },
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
