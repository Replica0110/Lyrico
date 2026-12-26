package com.lonx.lyrico.ui.screens.artist.poster

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.dialog.DialogWithValue
import com.lonx.lyrico.ui.components.dialog.MiuixDialog
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.dialog.dialogInputFocusModifier
import dev.jeziellago.compose.markdowntext.MarkdownText
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun ArtistPosterFoldersDialogsMiuix(
    state: ArtistPosterFoldersDialogState,
    actions: ArtistPosterFoldersDialogActions,
) {

        val folder = state.folder
    val file = state.file
        YesNoDialog(
            show = state.showDeleteFile && file != null, title = stringResource(R.string.dialog_delete_file_title),
            summary = stringResource(R.string.dialog_delete_file_content, file?.name.orEmpty()),
            onDismissRequest = { actions.onDismissDelete() },
            onConfirm = { file?.let { actions.onDelete(it) } }
        )
        val showRename = state.showRenameFile && file != null
        YesNoDialog(
            show = showRename, title = stringResource(R.string.dialog_rename_title),
            confirmEnabled = state.proposedName != null && state.proposedName != file?.name && !state.isEditing,
            onDismissRequest = { actions.onDismissRename() },
            onConfirm = { file?.let { target ->
                actions.onRename(target, state.renameStem) {}
            } },
            content = {
                TextField(
                    state = state.renameState,
                    modifier = Modifier.fillMaxWidth().then(dialogInputFocusModifier(state.renameState, showRename)),
                    trailingIcon = {
                        Text("." + file?.name?.substringAfterLast('.').orEmpty(), modifier = Modifier.padding(horizontal = 12.dp))
                    },
                    lineLimits = TextFieldLineLimits.SingleLine,
                )
                Text(stringResource(R.string.poster_rename_hint), style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.padding(top = 8.dp))
                if (state.proposedName == null) Text(stringResource(R.string.poster_rename_invalid),
                    style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp))
            }
        )
        MiuixDialog(
            title = stringResource(R.string.artist_poster_naming),
            show = state.showHelp,
            onDismissRequest = { actions.onDismissHelp() }
        ) {
            Column(Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                Text(
                    stringResource(R.string.artist_poster_folders_summary),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    style = MiuixTheme.textStyles.body2,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                MarkdownText(
                    modifier = Modifier.fillMaxWidth(),
                    markdown = stringResource(R.string.artist_poster_folders_help),
                    linkColor = MiuixTheme.colorScheme.primary,
                    style = MiuixTheme.textStyles.body2.copy(
                        color = MiuixTheme.colorScheme.onSurface
                    )
                )
            }
        }
        if (folder != null) {
            MiuixDialog(
                title = stringResource(R.string.artist_poster_folder_details),
                show = state.showFolderDetails,
                onDismissRequest = { actions.onDismissFolderDetails() }
            ) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(folder.name, style = MiuixTheme.textStyles.title4)
                    Text(
                        folder.path,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Text(
                        stringResource(R.string.artist_poster_folder_status, folder.posters.orEmpty().size, folder.matchedPosterCount),
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }
            }
        }
        DialogWithValue(if (state.showRemoveDialog) folder?.path else null) { path, show, finish ->
            MiuixDialog(
                title = stringResource(R.string.dialog_remove_folder_title),
                show = show,
                onDismissRequest = actions.onDismissRemove,
                onDismissFinished = finish,
            ) {
                Column {
                    Text(path, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                    Text(
                        stringResource(R.string.artist_poster_folder_remove_tip),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        fontSize = MiuixTheme.textStyles.body2.fontSize
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(
                            text = stringResource(R.string.cancel),
                            onClick = actions.onDismissRemove,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(20.dp))
                        TextButton(
                            text = stringResource(R.string.confirm),
                            onClick = {
                                if (show) {
                                    actions.onRemoveFolder()
                                    actions.onDismissRemove()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.textButtonColorsPrimary()
                        )
                    }
                }
            }
        }

}
