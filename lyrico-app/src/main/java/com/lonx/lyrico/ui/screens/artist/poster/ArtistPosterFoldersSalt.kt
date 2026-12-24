@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.artist.poster

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.ArtistPosterFolderIllustration
import com.lonx.lyrico.ui.components.library.illustration.LoadErrorIllustration
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.popup.PopupMenu
import com.moriafly.salt.ui.popup.PopupMenuItem
import com.moriafly.salt.ui.popup.rememberPopupState


@Composable
internal fun ArtistPosterFoldersPageSalt(
    state: ArtistPosterFoldersUiState,
    previewUri: String?,
    actions: ArtistPosterFoldersActions,
) {
    val topMenu = rememberPopupState()
    val menuEnabled = !state.isLoading && !state.isEditing
    PageScaffold(
        title = stringResource(R.string.artist_poster_folders),
        onBack = actions.onBack,
        actions = {
            Box {
                SaltIconButton(
                    LucideIcons.EllipsisVertical,
                    stringResource(R.string.cd_more_actions),
                    enabled = menuEnabled,
                    onClick = { topMenu.expend() },
                )
                PopupMenu(
                    expanded = topMenu.expend,
                    onDismissRequest = topMenu::dismiss,
                ) {
                    PopupMenuItem(
                        text = stringResource(R.string.artist_poster_naming),
                        onClick = { topMenu.dismiss(); actions.onShowHelp() },
                    )
                    if (state.folder != null) {
                        PopupMenuItem(
                            text = stringResource(R.string.artist_poster_folder_details),
                            onClick = { topMenu.dismiss(); actions.onShowFolderDetails() },
                        )
                        PopupMenuItem(
                            text = stringResource(R.string.action_refresh_folder),
                            onClick = { topMenu.dismiss(); actions.onRefresh() },
                        )
                        PopupMenuItem(
                            text = stringResource(R.string.artist_poster_folder_change),
                            onClick = { topMenu.dismiss(); actions.onChangeFolder() },
                        )
                        PopupMenuItem(
                            text = stringResource(R.string.folder_action_remove),
                            onClick = { topMenu.dismiss(); actions.onRemove() },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
            val folder = state.folder
            if (folder != null) {
                ArtistPosterFolderContentsSalt(
                    folder = folder,
                    revision = state.revision,
                    isLoading = state.isLoading,
                    enabled = !state.isEditing,
                    hasError = state.error,
                    onChangeFolder = actions.onChangeFolder,
                    onRefresh = actions.onRefresh,
                    onFileMenu = actions.onFileMenu,
                    onCrop = actions.onCrop,
                    onRename = actions.onRename,
                    onArtistDetails = actions.onArtistDetails,
                    onPreviewSelection = actions.onPreviewSelection,
                    previewUri = previewUri,
                    onDismissPreview = actions.onDismissPreview,
                    padding = scaffoldContentPadding(padding, horizontalExtra = 12.dp, bottomExtra = 12.dp),
                    nestedScrollConnection = null,
                )
            } else if (state.isLoading) {
                Box(
                    Modifier.fillMaxSize().padding(scaffoldContentPadding(padding)),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.CircularProgressIndicator(
                        color = SaltTheme.colors.highlight,
                        trackColor = SaltTheme.colors.stroke,
                    )
                }
            } else {
                IllustratedEmptyState(
                    illustration = {
                        if (state.error) LoadErrorIllustration(it) else ArtistPosterFolderIllustration(it)
                    },
                    title = stringResource(R.string.artist_poster_folder_not_selected),
                    summary = stringResource(if (state.error) R.string.artist_poster_folder_error else R.string.artist_poster_folders_empty),
                    icon = LucideIcons.FolderPlus,
                    actionText = stringResource(R.string.artist_poster_folder_add),
                    onAction = actions.onChangeFolder,
                    modifier = Modifier.fillMaxSize().padding(scaffoldContentPadding(padding)),
                )
            }
        }
    }
}
