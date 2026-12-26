package com.lonx.lyrico.ui.components.song

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.dialog.dialogInputFocusModifier
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.theme.LocalUiEngine

@Composable
fun SongActionSheets(
    selectedSong: SongListRow?,
    showMenuSheet: Boolean,
    showDetailSheet: Boolean,
    showDeleteDialog: Boolean,
    showRenameDialog: Boolean,
    onDismissMenu: () -> Unit,
    onDismissMenuFinished: () -> Unit,
    onDismissDetail: () -> Unit,
    onDismissDelete: () -> Unit,
    onDismissRename: () -> Unit,
    onShowDetail: () -> Unit,
    onShowDelete: () -> Unit,
    onShowRename: () -> Unit,
    onPlay: (Context, SongListRow, (String) -> Unit) -> Unit,
    onDelete: (SongListRow) -> Unit,
    onRename: (SongListRow, String) -> Unit,
) {
    val context = LocalContext.current
    val messages = LocalTopMessages.current
    val song = selectedSong

    val shareTitle = stringResource(R.string.share_chooser_title)
    if (song != null) {
        SongMenuBottomSheet(
            show = showMenuSheet,
            song = song,
            onDismissRequest = onDismissMenu,
            onDismissFinished = onDismissMenuFinished,
            onPlay = {
                onDismissMenu()
                onPlay(context, song) { messages.show(it, MessageKind.Error) }
            },
            showInfo = onShowDetail,
            onDelete = onShowDelete,
            onRename = onShowRename,
            onShare = {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "audio/*"
                    putExtra(Intent.EXTRA_STREAM, song.uri.toUri())
                    putExtra(Intent.EXTRA_TITLE, song.title ?: song.fileName)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                context.startActivity(Intent.createChooser(intent, shareTitle))
            },
        )

        SongDetailBottomSheet(
            show = showDetailSheet,
            song = song,
            onDismissRequest = onDismissDetail,
        )

        YesNoDialog(
            title = stringResource(R.string.dialog_delete_file_title),
            show = showDeleteDialog,
            summary = stringResource(R.string.dialog_delete_file_content, song.fileName),
            onConfirm = {
                onDismissMenu()
                onDelete(song)
            },
            onDismissRequest = onDismissDelete,
        )

        RenameSongDialog(
            show = showRenameDialog,
            song = song,
            onDismissRequest = onDismissRename,
            onConfirm = { newFileName -> onRename(song, newFileName) },
        )
    }
}

@Composable
private fun RenameSongDialog(
    show: Boolean,
    song: SongListRow,
    onDismissRequest: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val extensionDot = if (!song.fileExtension.isNullOrEmpty()) "." + song.fileExtension else ""
    val oldName = song.fileName.substringBeforeLast('.')

    val nameState = remember(show, song.uri, song.fileName) { TextFieldState(oldName) }
    val newName = nameState.text.toString()

    YesNoDialog(
        title = stringResource(R.string.dialog_rename_title),
        show = show,
        confirmEnabled = newName.isNotBlank() && newName.trim() + extensionDot != song.fileName,
        onDismissRequest = onDismissRequest,
        onConfirm = {
            val fullNewName = newName.trim() + extensionDot
            if (newName.isNotBlank() && fullNewName != song.fileName) {
                onConfirm(fullNewName)
            }
        },
        content = {
            val inputModifier = dialogInputFocusModifier(nameState, show)
            when (LocalUiEngine.current) {
                UiEngine.SALT -> RenameSongInputSalt(nameState, oldName, extensionDot, inputModifier)
                UiEngine.MIUIX -> RenameSongInputMiuix(nameState, oldName, extensionDot, inputModifier)
            }
        },
    )
}
