@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.folder

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.entity.FolderEntity
import com.lonx.lyrico.data.song.library.SongSortBy
import com.lonx.lyrico.data.song.library.SortOrder
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.components.tabs.AppTabs
import com.moriafly.salt.ui.ItemTip
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.popup.PopupActionMenu
import com.moriafly.salt.ui.popup.rememberPopupState


@Composable
internal fun FolderManagerSalt(
    state: FolderManagerPresentationState,
    onBack: () -> Unit,
    onAddFolder: () -> Unit,
    onBreadcrumbClick: (Long) -> Unit,
    onTabSelected: (Int) -> Unit,
    onSortByChange: (SongSortBy) -> Unit,
    onSortOrderChange: (SortOrder) -> Unit,
    onDismissRemove: () -> Unit,
    onConfirmRemove: () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    PageScaffold(
        title = state.title,
        onBack = onBack,
        selection = state.selection,
        actions = {
            if (state.isRoot) {
                SaltIconButton(
                    icon = LucideIcons.FolderPlus,
                    label = stringResource(R.string.action_add_folder),
                    onClick = onAddFolder,
                )
            }
            if (state.showSortAction) {
                Box {
                    val popup = rememberPopupState()
                    SaltIconButton(
                        icon = LucideIcons.Sort,
                        label = stringResource(R.string.cd_sort),
                        onClick = popup::expend,
                    )
                    PopupActionMenu(
                        expanded = popup.expend,
                        onDismissRequest = popup::dismiss,
                    ) {
                        SortOrder.entries.forEach { direction ->
                            radioItem(
                                text = { Text(stringResource(direction.labelRes)) },
                                selected = direction == state.sortInfo.order,
                                onClick = { onSortOrderChange(direction) },
                                closeOnClick = false,
                            )
                        }
                        divider()
                        SongSortBy.entries.forEach { field ->
                            radioItem(
                                text = { Text(stringResource(field.labelRes)) },
                                selected = field == state.sortInfo.sortBy,
                                onClick = { onSortByChange(field) },
                                closeOnClick = false,
                            )
                        }
                    }
                }
            }
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldContentPadding(paddingValues))
        ) {
            FolderPathHeader(
                breadcrumbs = state.breadcrumbs,
                folderCount = state.folderCount,
                songCount = state.songCount,
                onBreadcrumbClick = onBreadcrumbClick,
            )

            state.error?.let { error ->
                ItemTip(stringResource(R.string.folder_operation_failed, error))
            }

            val labels = listOf(
                "${state.foldersLabel} (${state.folderCount})",
                "${state.songsLabel} (${state.songCount})",
            )
            AppTabs(
                tabs = labels,
                selectedIndex = state.selectedTab,
                onSelected = onTabSelected,
            )

            content(Modifier.weight(1f))
        }
    }

    RemoveFolderDialogSalt(
        folder = state.folderToRemove,
        show = state.showRemoveFolderDialog,
        onDismissRequest = onDismissRemove,
        onConfirm = onConfirmRemove,
    )
}

/** 移除已添加目录的确认框；内容在关闭动画期间仍需可见，因此按 [folder] 是否为空渲染。 */
@Composable
private fun RemoveFolderDialogSalt(
    folder: FolderEntity?,
    show: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
) {
    val target = folder ?: return
    YesNoDialog(
        show = show,
        title = stringResource(R.string.dialog_remove_folder_title),
        summary = target.path + "\n\n" + stringResource(R.string.dialog_remove_folder_content_tip),
        onDismissRequest = onDismissRequest,
        onConfirm = onConfirm,
    )
}
