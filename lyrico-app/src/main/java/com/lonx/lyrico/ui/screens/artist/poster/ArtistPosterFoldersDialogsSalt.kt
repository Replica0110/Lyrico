package com.lonx.lyrico.ui.screens.artist.poster

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.dialog.SaltConfirmDialog
import com.lonx.lyrico.ui.components.dialog.dialogInputFocusModifier
import com.lonx.lyrico.ui.components.input.SaltTextInput
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import dev.jeziellago.compose.markdowntext.MarkdownText


@Composable
internal fun ArtistPosterFoldersDialogsSalt(
    state: ArtistPosterFoldersDialogState,
    actions: ArtistPosterFoldersDialogActions,
) {

        // Salt 原生弹窗：保留取消、点击外部、关闭完成与校验失败不关窗的语义。
        val folder = state.folder
    val file = state.file
        if (state.showDeleteFile && file != null) {
            com.lonx.lyrico.ui.components.dialog.SaltConfirmDialog(
                title = stringResource(R.string.dialog_delete_file_title),
                summary = stringResource(R.string.dialog_delete_file_content, file.name),
                onDismissRequest = { actions.onDismissDelete() },
                onConfirm = { actions.onDelete(file) },
                cancelText = stringResource(R.string.cancel),
                confirmText = stringResource(R.string.confirm),
            )
        }
        // 重命名需要固定扩展名、校验提示与禁用确认，Salt 的 InputDialog 没有这些槽位，走共享扩展弹窗。
        val showRename = state.showRenameFile && file != null
        SaltConfirmDialog(
            show = showRename,
            title = stringResource(R.string.dialog_rename_title),
            confirmEnabled = state.proposedName != null && state.proposedName != file?.name && !state.isEditing,
            onDismissRequest = { actions.onDismissRename() },
            onConfirm = {
                file?.let { target ->
                    actions.onRename(target, state.renameStem) {}
                }
            },
            cancelText = stringResource(R.string.cancel),
            confirmText = stringResource(R.string.confirm),
        ) {
            RoundedColumn(paddingValues = PaddingValues(0.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        SaltTextInput(
                            state = state.renameState,
                            modifier = dialogInputFocusModifier(state.renameState, showRename),
                        )
                    }
                    if (state.fileExtension.isNotEmpty()) Text(
                        "." + state.fileExtension, style = SaltTheme.textStyles.main,
                        color = SaltTheme.colors.subText,
                        modifier = Modifier.padding(start = 8.dp))
                }
            }
            Text(
                stringResource(R.string.poster_rename_hint),
                style = SaltTheme.textStyles.sub,
                color = SaltTheme.colors.subText,
                modifier = Modifier.padding(top = 8.dp))
            if (state.proposedName == null) Text(
                stringResource(R.string.poster_rename_invalid),
                style = SaltTheme.textStyles.sub,
                color = SaltTheme.colors.error,
                modifier = Modifier.padding(top = 8.dp))
        }
        if (state.showHelp) {
            com.lonx.lyrico.ui.components.dialog.SaltBasicDialog(onDismissRequest = { actions.onDismissHelp() }) {
                com.lonx.lyrico.ui.components.dialog.SaltDialogTitle(stringResource(R.string.artist_poster_naming))
                Column(Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    Text(
                        stringResource(R.string.artist_poster_folders_summary),
                        color = SaltTheme.colors.subText,
                        style = SaltTheme.textStyles.main,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    MarkdownText(
                        modifier = Modifier.fillMaxWidth(),
                        markdown = stringResource(R.string.artist_poster_folders_help),
                        linkColor = SaltTheme.colors.highlight,
                        style = SaltTheme.textStyles.main.copy(
                            color = SaltTheme.colors.text
                        )
                    )
                }
            }
        }
        if (folder != null && state.showFolderDetails) {
            com.lonx.lyrico.ui.components.dialog.SaltBasicDialog(onDismissRequest = { actions.onDismissFolderDetails() }) {
                com.lonx.lyrico.ui.components.dialog.SaltDialogTitle(stringResource(R.string.artist_poster_folder_details))
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(folder.name, style = SaltTheme.textStyles.main)
                    Text(
                        folder.path,
                        color = SaltTheme.colors.subText,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Text(
                        stringResource(R.string.artist_poster_folder_status, folder.posters.orEmpty().size, folder.matchedPosterCount),
                        style = SaltTheme.textStyles.main,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }
            }
        }
        if (state.showRemoveDialog && folder != null) {
            com.lonx.lyrico.ui.components.dialog.SaltConfirmDialog(
                title = stringResource(R.string.dialog_remove_folder_title),
                summary = folder.path + "\n\n" + stringResource(R.string.artist_poster_folder_remove_tip),
                onDismissRequest = { actions.onDismissRemove() },
                onConfirm = { actions.onRemoveFolder(); actions.onDismissRemove() },
                cancelText = stringResource(R.string.cancel),
                confirmText = stringResource(R.string.confirm),
            )
        }

}
