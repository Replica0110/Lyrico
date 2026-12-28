package com.lonx.lyrico.ui.screens.artist.poster

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.TopBarIcons
import com.lonx.lyrico.ui.components.input.MiuixMenuButton
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.ArtistPosterFolderIllustration
import com.lonx.lyrico.ui.components.library.illustration.LoadErrorIllustration
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon


@Composable
internal fun ArtistPosterFoldersPageMiuix(
    state: ArtistPosterFoldersUiState,
    previewUri: String?,
    actions: ArtistPosterFoldersActions,
) {
    val scrollBehavior = rememberPageScrollBehavior()
    val menuEnabled = !state.isLoading && !state.isEditing
    PageScaffold(
        title = stringResource(R.string.artist_poster_folders),
        onBack = actions.onBack,
        miuixTopBar = {
            MiuixTopAppBar(
                title = stringResource(R.string.artist_poster_folders),
                color = Color.Transparent,
                defaultWindowInsetsPadding = false,
                navigationIcon = {
                    MiuixTopBarIconButton(onClick = actions.onBack) {
                        Icon(TopBarIcons.ArrowLeft, stringResource(R.string.artist_poster_back))
                    }
                },
                actions = {
                    MiuixMenuButton(
                        entry = DropdownEntry(
                            items = buildList {
                                add(DropdownItem(text = stringResource(R.string.artist_poster_naming), onClick = actions.onShowHelp))
                                if (state.folder != null) {
                                    add(DropdownItem(text = stringResource(R.string.artist_poster_folder_details), onClick = actions.onShowFolderDetails))
                                    add(DropdownItem(text = stringResource(R.string.action_refresh_folder), onClick = actions.onRefresh))
                                    add(DropdownItem(text = stringResource(R.string.artist_poster_folder_change), onClick = actions.onChangeFolder))
                                    add(DropdownItem(text = stringResource(R.string.folder_action_remove), onClick = actions.onRemove))
                                }
                            },
                        ),
                        enabled = menuEnabled,
                    ) {
                        Icon(TopBarIcons.EllipsisVertical, stringResource(R.string.cd_more_actions))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
            val folder = state.folder
            if (folder != null) {
                ArtistPosterFolderContentsMiuix(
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
                    scrollBehavior = scrollBehavior,
                )
            } else if (state.isLoading) {
                Box(
                    Modifier.fillMaxSize().padding(scaffoldContentPadding(padding)),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator() }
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
