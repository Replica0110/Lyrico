package com.lonx.lyrico.ui.screens.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.batch.BatchTaskRepository
import com.lonx.lyrico.data.batch.BatchTaskType
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.db.entity.BatchTaskEntity
import com.lonx.lyrico.ui.components.bar.SelectionTopBarState
import com.lonx.lyrico.ui.components.fab.GlassFabBackdropMiuix
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.LibraryDetailGrid
import com.lonx.lyrico.ui.components.library.LibraryDetailScaffold
import com.lonx.lyrico.ui.components.library.SelectableLibraryItem
import com.lonx.lyrico.ui.components.library.illustration.SongsIllustration
import com.lonx.lyrico.ui.components.song.SongActionSheets
import com.lonx.lyrico.ui.components.song.SongListContext
import com.lonx.lyrico.ui.components.song.SongListItemActions
import com.lonx.lyrico.ui.components.song.SongListItemContent
import com.lonx.lyrico.ui.navigation.AppNavigator
import com.lonx.lyrico.ui.navigation.EditMetadataDestination
import com.lonx.lyrico.ui.screens.batch.SongBatchSelectionActions
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

/** 艺术家与专辑共用歌曲交互。碟号标题仅用于排版，范围选择始终使用原始曲序。 */
@Composable
internal fun LibraryDetailScreen(
    navigator: AppNavigator,
    loadedSongs: List<SongListRow>?,
    songContext: SongListContext,
    name: String,
    relatedTab: String,
    header: @Composable () -> Unit,
    songActionsEnabled: Boolean = true,
    actions: @Composable () -> Unit = {},
    related: @Composable () -> LibraryDetailGrid,
) {
    val songs = loadedSongs.orEmpty()
    val viewModel: SongSelectionViewModel = koinViewModel()
    val selectionMode by viewModel.isSelectionMode.collectAsStateWithLifecycle()
    val selecting = songActionsEnabled && selectionMode
    val selected by viewModel.selectedSongUris.collectAsStateWithLifecycle()
    val swipeAnchor by viewModel.swipeAnchorUri.collectAsStateWithLifecycle()
    var fabExpanded by remember(selecting) { mutableStateOf(false) }
    var menuSong by remember { mutableStateOf<SongListRow?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    var showDetail by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    val swipeLabel = stringResource(
        when {
            !selecting -> R.string.swipe_selection_enter_selection
            swipeAnchor == null -> R.string.swipe_selection_range_start
            else -> R.string.swipe_selection_range_end
        }
    )
    val secondaryLabel = if (selecting) null else stringResource(R.string.swipe_selection_range_start)
    val selection = if (selecting) {
        val allSelected = songs.isNotEmpty() && songs.all { it.uri in selected }
        SelectionTopBarState(
            title = stringResource(R.string.selection_mode_selected_count, selected.size),
            allSelected = allSelected,
            onClose = viewModel::exitSelectionMode,
            onToggleAll = { if (allSelected) viewModel.deselectAll() else viewModel.selectAll(songs) },
        )
    } else null
    BackHandler(enabled = selecting) {
        if (fabExpanded) fabExpanded = false else viewModel.exitSelectionMode()
    }

    val sections = remember(songs, songContext) {
        if (songContext == SongListContext.Album) albumDiscSections(songs)
        else listOf(DiscSection(null, songs))
    }
    GlassFabBackdropMiuix(enabled = selecting, background = {
        LibraryDetailScaffold(
            name = name,
            relatedTab = relatedTab,
            selection = selection,
            onBack = navigator::back,
            actions = actions,
            header = header,
            songs = {
                if (loadedSongs != null && songs.isEmpty()) {
                    item("empty") {
                        IllustratedEmptyState(
                            illustration = { SongsIllustration(it) },
                            title = stringResource(R.string.empty_songs_title),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                sections.forEach { section ->
                    if (sections.size > 1 || (section.number ?: 0) > 1) {
                        item(key = "disc-${section.number}", contentType = "disc") {
                            AlbumDiscHeader(section)
                        }
                    }
                    items(
                        items = section.songs,
                        key = { song -> song.uri.takeIf { it.isNotBlank() && it != "0" } ?: "song-${song.id}" },
                        contentType = { "song" },
                    ) { song ->
                        if (!songActionsEnabled) {
                            SongListItemContent(
                                song = song,
                                context = songContext,
                                modifier = Modifier.padding(vertical = 8.dp).alpha(0.5f).semantics { disabled() },
                            )
                            return@items
                        }
                        val isSelected = song.uri in selected
                        val toggle = { viewModel.toggleSelection(song.uri) }
                        SelectableLibraryItem(
                            itemKey = song.uri,
                            isSelectionMode = selecting,
                            isSelected = isSelected,
                            swipeSelectionLabel = swipeLabel,
                            swipeSelectionSecondaryLabel = secondaryLabel,
                            onClick = { navigator.navigate(EditMetadataDestination(songFileUri = song.uri)) },
                            onToggleSelection = toggle,
                            onSwipeSelection = { viewModel.swipeSelect(song, songs) },
                        ) {
                            SongListItemContent(
                                song = song,
                                context = songContext,
                                trailingContent = {
                                    Box(Modifier.padding(end = 8.dp)) {
                                        SongListItemActions(
                                            isSelectionMode = selecting,
                                            isSelected = isSelected,
                                            onToggleSelection = toggle,
                                            onShowMenu = {
                                                menuSong = song
                                                showMenu = true
                                            },
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            },
            related = related,
        )
    }) {
        SongActionSheets(
            selectedSong = menuSong,
            showMenuSheet = showMenu,
            showDetailSheet = showDetail,
            showDeleteDialog = showDelete,
            showRenameDialog = showRename,
            onDismissMenu = { showMenu = false },
            onDismissMenuFinished = {
                if (!showMenu && !showDetail && !showDelete && !showRename) menuSong = null
            },
            onDismissDetail = { showDetail = false },
            onDismissDelete = { showDelete = false },
            onDismissRename = { showRename = false },
            onShowDetail = { showDetail = true },
            onShowDelete = { showDelete = true },
            onShowRename = { showRename = true },
            onDelete = viewModel::delete,
            onRename = viewModel::renameSong,
        )
        val tasks: BatchTaskRepository = koinInject()
        if (rememberDetailBatchActions(selecting, tasks::getActiveTasks)) {
            SongBatchSelectionActions(
                navigator = navigator,
                songs = songs,
                show = selecting,
                expanded = fabExpanded,
                selectedSongUris = selected,
                onExpandedChange = { fabExpanded = it },
                onSetSelectionUris = viewModel::setSelectionUris,
                onBatchDelete = viewModel::batchDelete,
                onBatchShare = viewModel::batchShare,
            )
        }
    }
}

/** 仅在首次选择或需要恢复任务时挂载，退出多选后仍接收进度和系统授权结果。 */
@Composable
internal fun rememberDetailBatchActions(
    selecting: Boolean,
    activeTasks: suspend () -> List<BatchTaskEntity>,
): Boolean {
    var attached by rememberSaveable { mutableStateOf(selecting) }
    if (!attached) {
        LaunchedEffect(selecting) {
            // 标签编辑和重命名各有独立页面，进度不由歌曲多选菜单管理。
            val needed = selecting || activeTasks().any {
                it.type != BatchTaskType.EDIT_TAGS && it.type != BatchTaskType.RENAME_FILES
            }
            if (needed) attached = true
        }
    }
    return selecting || attached
}
