package com.lonx.lyrico.ui.components.song

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.DialogWithValue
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
    val shareTitle = stringResource(R.string.share_chooser_title)
    selectedSong?.let { song ->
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
    }

    // 菜单可以在对话框关闭后继续使用选中的歌曲。先清除本次操作的目标，避免同帧重复提交。
    var pendingSong by remember(selectedSong, showDeleteDialog, showRenameDialog) {
        mutableStateOf(selectedSong.takeIf { showDeleteDialog || showRenameDialog })
    }
    fun dismissAction(dismiss: () -> Unit) {
        if (pendingSong == null) return
        pendingSong = null
        dismiss()
    }

    YesNoDialog(
        title = stringResource(R.string.dialog_delete_file_title),
        show = showDeleteDialog && pendingSong != null,
        summary = pendingSong?.let { stringResource(R.string.dialog_delete_file_content, it.fileName) },
        onConfirm = {
            pendingSong?.let {
                onDismissMenu()
                onDelete(it)
            }
        },
        onDismissRequest = { dismissAction(onDismissDelete) },
    )

    DialogWithValue(pendingSong.takeIf { showRenameDialog }) { song, show, finish ->
        RenameSongDialog(
            show = show,
            song = song,
            onDismissRequest = { dismissAction(onDismissRename) },
            onDismissFinished = finish,
            onConfirm = { newFileName -> pendingSong?.let { onRename(it, newFileName) } },
        )
    }
}

@Composable
private fun RenameSongDialog(
    show: Boolean,
    song: SongListRow,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val extensionDot = if (!song.fileExtension.isNullOrEmpty()) "." + song.fileExtension else ""
    val oldName = song.fileName.substringBeforeLast('.')

    val nameState = remember { TextFieldState(oldName) }
    val newName = nameState.text.toString()

    YesNoDialog(
        title = stringResource(R.string.dialog_rename_title),
        show = show,
        confirmEnabled = newName.isNotBlank() && newName.trim() + extensionDot != song.fileName,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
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
