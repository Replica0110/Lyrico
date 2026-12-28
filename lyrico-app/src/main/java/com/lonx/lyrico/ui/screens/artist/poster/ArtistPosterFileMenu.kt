package com.lonx.lyrico.ui.screens.artist.poster

import android.graphics.Bitmap
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.artwork.ArtistPosterFile
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.domain.poster.PosterFileEditNames
import com.lonx.lyrico.ui.components.dialog.DialogWithValue
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.image.ImageViewer
import com.lonx.lyrico.ui.components.image.ImageViewerItem
import com.lonx.lyrico.ui.components.image.ImageViewerMenuAction
import com.lonx.lyrico.ui.components.image.ImageViewerSource
import com.lonx.lyrico.ui.components.sheet.ItemMenuAction
import com.lonx.lyrico.ui.components.sheet.ItemMenuBottomSheet
import com.lonx.lyrico.ui.theme.LocalUiEngine

@Composable
internal fun ArtistPosterFileMenu(
    state: ArtistPosterFoldersUiState,
    file: ArtistPosterFile?,
    show: Boolean,
    onDismissRequest: () -> Unit,
    onArtistDetails: (Long) -> Unit,
    onRename: (ArtistPosterFile, String, (ArtistPosterFile) -> Unit) -> Unit,
    onDeleteRequest: () -> Unit,
    onCropRequest: (ArtistPosterFile) -> Unit,
    onCrop: (ArtistPosterFile, Bitmap) -> Unit,
) {
    var previewUri by remember(state.folder?.uri) { mutableStateOf<String?>(null) }
    val files = state.folder?.posters.orEmpty()
    val previewIndex = previewUri?.let { uri -> files.indexOfFirst { it.uri == uri } } ?: -1
    var renameTarget by remember(state.folder?.uri, previewIndex >= 0) { mutableStateOf<ArtistPosterFile?>(null) }
    val enabled = !state.isEditing
    val renameLabel = stringResource(R.string.action_rename)
    val detailsLabel = stringResource(R.string.poster_artist_details)
    val unmatchedLabel = stringResource(R.string.poster_artist_unmatched)
    ItemMenuBottomSheet(
        show = show,
        label = file?.name.orEmpty(),
        enableNestedScroll = false,
        onDismissRequest = onDismissRequest,
    ) {
        ItemMenuAction(
            icon = LucideIcons.Image,
            tone = PreferenceIconTone.Teal,
            title = stringResource(R.string.poster_view_artwork),
            enabled = file != null && enabled,
            onClick = { onDismissRequest(); previewUri = file?.uri },
        )
        ItemMenuAction(
            icon = LucideIcons.Users,
            tone = PreferenceIconTone.Orange,
            title = detailsLabel,
            summary = if (file?.artistId == null) unmatchedLabel else null,
            enabled = file?.artistId != null && !state.isLoading && enabled,
            onClick = {
                onDismissRequest()
                file?.artistId?.let(onArtistDetails)
            },
        )
        ItemMenuAction(
            icon = LucideIcons.Pencil,
            tone = PreferenceIconTone.Appearance,
            title = renameLabel,
            enabled = enabled,
            onClick = { onDismissRequest(); renameTarget = file },
        )
        if (file?.name?.substringAfterLast('.')?.lowercase() in listOf("jpg", "jpeg", "png", "webp")) {
            ItemMenuAction(
                icon = LucideIcons.Crop,
                tone = PreferenceIconTone.Tools,
                title = stringResource(R.string.label_crop_artist_image),
                enabled = enabled,
                onClick = { onDismissRequest(); file?.let(onCropRequest) },
            )
        }
        ItemMenuAction(
            icon = LucideIcons.Trash,
            tone = PreferenceIconTone.Danger,
            title = stringResource(R.string.action_delete),
            enabled = enabled,
            onClick = { onDismissRequest(); onDeleteRequest() },
        )
    }

    // 玻璃弹窗依赖当前窗口的弹层和背景，预览打开后由预览窗口承载。
    val renameDialog: @Composable () -> Unit = {
        DialogWithValue(renameTarget) { target, visible, finish ->
            val input = rememberTextFieldState(target.name.substringBeforeLast('.'))
            val stem = input.text.toString()
            val otherNames = remember(files, target.uri) { files.filter { it.uri != target.uri }.map { it.name } }
            val proposedName = PosterFileEditNames.rename(target.name, stem, otherNames)
            YesNoDialog(
                show = visible,
                title = stringResource(R.string.dialog_rename_title),
                confirmEnabled = proposedName != null && proposedName != target.name && enabled,
                onDismissRequest = { renameTarget = null },
                onDismissFinished = finish,
                onConfirm = {
                    onRename(target, stem) { renamed ->
                        if (previewUri == target.uri) previewUri = renamed.uri
                    }
                },
                content = {
                    val extension = target.name.substringAfterLast('.', "")
                    when (LocalUiEngine.current) {
                        UiEngine.MIUIX -> ArtistPosterRenameContentMiuix(input, visible, extension, invalid = proposedName == null)
                        UiEngine.SALT -> ArtistPosterRenameContentSalt(input, visible, extension, invalid = proposedName == null)
                    }
                },
            )
        }
    }
    if (previewIndex < 0) {
        renameDialog()
        return
    }
    ImageViewer(
        items = remember(files, state.revision) {
            files.map { poster ->
                ImageViewerItem(
                    poster.uri, poster.name, ImageViewerSource.Location(poster.uri),
                    isVideo = poster.name.endsWith(".mp4", true), revision = state.revision + poster.lastModified,
                )
            }
        },
        initialPage = previewIndex,
        actionsEnabled = enabled,
        cropTitle = stringResource(R.string.label_crop_artist_image),
        onCrop = { index, bitmap -> onCrop(files[index], bitmap) },
        menuActions = { index ->
            val poster = files[index]
            listOf(
                ImageViewerMenuAction(
                    title = renameLabel, icon = LucideIcons.Pencil, tone = PreferenceIconTone.Appearance,
                    enabled = enabled, onClick = { renameTarget = poster },
                ),
                ImageViewerMenuAction(
                    title = detailsLabel, icon = LucideIcons.Users, tone = PreferenceIconTone.Tools,
                    enabled = enabled && poster.artistId != null,
                    summary = if (poster.artistId == null) unmatchedLabel else null,
                    onClick = { poster.artistId?.let(onArtistDetails) },
                ),
            )
        },
        onCurrentChanged = { previewUri = files[it].uri },
        dialogs = renameDialog,
        onDismiss = { previewUri = null },
    )
}
