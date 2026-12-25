package com.lonx.lyrico.ui.screens.folder

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.db.entity.FolderEntity
import com.lonx.lyrico.data.song.library.SongSortBy
import com.lonx.lyrico.data.song.library.SortOrder
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import com.lonx.lyrico.ui.components.bar.SongSelectionTopAppBar
import com.lonx.lyrico.ui.components.dialog.MiuixDialog
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.input.MiuixMenuButton
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.scaffoldTopHorizontalPadding
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun FolderManagerMiuix(
    state: FolderManagerPresentationState,
    scrollBehavior: PageScrollBehavior,
    onBack: () -> Unit,
    onAddFolder: () -> Unit,
    onBreadcrumbClick: (Long) -> Unit,
    onTabSelected: (Int) -> Unit,
    onSortSelected: (SongSortBy) -> Unit,
    onSelectAll: (List<SongListRow>) -> Unit,
    onDeselectAll: () -> Unit,
    onExitSelection: () -> Unit,
    onDismissRemove: () -> Unit,
    onConfirmRemove: () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    PageScaffold(
        title = state.title,
        onBack = onBack,
        miuixTopBar = {
            AnimatedContent(
                targetState = state.isSelectionMode,
                label = "FolderManagerTopBarAnimation",
                transitionSpec = {
                    val animationDuration = 300
                    val enter = fadeIn(tween(animationDuration)) +
                        slideInVertically(
                            animationSpec = tween(
                                durationMillis = animationDuration,
                                easing = FastOutSlowInEasing,
                            ),
                            initialOffsetY = { -it / 3 },
                        )
                    val exit = fadeOut(tween(animationDuration)) +
                        slideOutVertically(
                            animationSpec = tween(
                                durationMillis = animationDuration,
                                easing = FastOutSlowInEasing,
                            ),
                            targetOffsetY = { -it / 3 },
                        )

                    (enter togetherWith exit).using(SizeTransform(clip = false))
                },
                modifier = Modifier.fillMaxWidth(),
            ) { selectionMode ->
                if (selectionMode) {
                    SongSelectionTopAppBar(
                        songs = state.currentSongs,
                        selectedSongUris = state.selectedSongUris,
                        scrollBehavior = scrollBehavior,
                        onSelectAll = onSelectAll,
                        onDeselectAll = onDeselectAll,
                        onClose = onExitSelection,
                    )
                } else {
                    MiuixTopAppBar(
                        title = state.title,
                        navigationIcon = {
                            MiuixTopBarIconButton(onClick = onBack) {
                                Icon(
                                    imageVector = LucideIcons.ArrowLeft,
                                    contentDescription = null,
                                )
                            }
                        },
                        actions = {
                            if (state.isRoot) {
                                MiuixTopBarIconButton(onClick = onAddFolder) {
                                    Icon(
                                        imageVector = LucideIcons.FolderPlus,
                                        contentDescription = stringResource(R.string.action_add_folder),
                                    )
                                }
                            }

                            if (state.showSortAction) {
                                MiuixMenuButton(
                                    entries = listOf(
                                        DropdownEntry(
                                            items = SongSortBy.entries.map { sortType ->
                                                val isSelected = state.sortInfo.sortBy == sortType
                                                DropdownItem(
                                                    text = stringResource(sortType.labelRes),
                                                    selected = isSelected,
                                                    summary = if (isSelected) {
                                                        sortOrderLabel(state.sortInfo.order)
                                                    } else {
                                                        null
                                                    },
                                                    onClick = { onSortSelected(sortType) },
                                                )
                                            },
                                        )
                                    ),
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Sort,
                                        contentDescription = stringResource(R.string.cd_sort),
                                    )
                                }
                            }
                        },
                        scrollBehavior = scrollBehavior,
                    )
                }
            }
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldTopHorizontalPadding(paddingValues))
        ) {
            FolderPathHeader(
                breadcrumbs = state.breadcrumbs,
                folderCount = state.folderCount,
                songCount = state.songCount,
                onBreadcrumbClick = onBreadcrumbClick,
            )

            state.error?.let { error ->
                Text(
                    text = stringResource(R.string.folder_operation_failed, error),
                    fontSize = MiuixTheme.textStyles.footnote1.fontSize,
                    color = MiuixTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }

            FolderTabsMiuix(
                foldersLabel = state.foldersLabel,
                songsLabel = state.songsLabel,
                folderCount = state.folderCount,
                songCount = state.songCount,
                selectedIndex = state.selectedTab,
                onSelected = onTabSelected,
            )

            content(Modifier.fillMaxWidth().weight(1f))
        }
    }

    RemoveFolderDialogMiuix(
        folder = state.folderToRemove,
        show = state.showRemoveFolderDialog,
        onDismissRequest = onDismissRemove,
        onConfirm = onConfirmRemove,
    )
}

@Composable
private fun FolderTabsMiuix(
    foldersLabel: String,
    songsLabel: String,
    folderCount: Int,
    songCount: Int,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
) {
    val labels = listOf("$foldersLabel ($folderCount)", "$songsLabel ($songCount)")
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 8.dp)
    ) {
        TabRowWithContour(
            tabs = labels,
            selectedTabIndex = selectedIndex,
            onTabSelected = onSelected,
        )
    }
}

@Composable
private fun sortOrderLabel(order: SortOrder): String = stringResource(
    when (order) {
        SortOrder.ASC -> R.string.sort_ascending
        SortOrder.DESC -> R.string.sort_descending
    }
)

/** 移除已添加目录的确认框；内容在关闭动画期间仍需可见，因此按 [folder] 是否为空渲染。 */
@Composable
private fun RemoveFolderDialogMiuix(
    folder: FolderEntity?,
    show: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
) {
    val target = folder ?: return
    val title = stringResource(R.string.dialog_remove_folder_title)
    MiuixDialog(
        title = title,
        show = show,
        onDismissRequest = onDismissRequest,
    ) {
        Column {
            Text(
                text = target.path,
                modifier = Modifier.fillMaxWidth(),
                color = MiuixTheme.colorScheme.onBackground,
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.dialog_remove_folder_content_tip),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                fontSize = MiuixTheme.textStyles.body2.fontSize,
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(
                    text = stringResource(R.string.cancel),
                    onClick = onDismissRequest,
                    modifier = Modifier.weight(1f),
                )

                Spacer(Modifier.width(20.dp))

                TextButton(
                    text = stringResource(R.string.confirm),
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}
