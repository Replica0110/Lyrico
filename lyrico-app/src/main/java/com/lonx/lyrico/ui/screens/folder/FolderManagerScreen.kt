package com.lonx.lyrico.ui.screens.folder

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.entity.FolderEntity
import com.lonx.lyrico.data.db.entity.SongEntity
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.library.SongSortBy
import com.lonx.lyrico.data.song.library.SongSortInfo
import com.lonx.lyrico.data.song.library.SortOrder
import com.lonx.lyrico.domain.folder.FolderBreadcrumb
import com.lonx.lyrico.domain.folder.breadcrumbsTo
import com.lonx.lyrico.domain.folder.buildFolderTree
import com.lonx.lyrico.domain.folder.folderDisplayName
import com.lonx.lyrico.platform.storage.UriUtils
import com.lonx.lyrico.ui.components.bar.SelectionTopBarState
import com.lonx.lyrico.ui.components.bar.SongSelectionTopAppBar
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.components.scaffold.scaffoldTopHorizontalPadding
import com.lonx.lyrico.ui.components.song.SongActionSheets
import com.lonx.lyrico.ui.components.tabs.AppTabs
import com.lonx.lyrico.ui.screens.batch.SongBatchSelectionActions
import com.lonx.lyrico.ui.screens.library.SongSelectionViewModel
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.EditMetadataDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel


/** 顶层目录没有对应实体，用负数占位与数据库自增 id 区分。 */
private const val ROOT_FOLDER_ID = -1L

@Composable
@Destination<RootGraph>(route = "folder_manager")
fun FolderManagerScreen(
    navigator: DestinationsNavigator,
) {
    val viewModel: FolderManagerViewModel = koinViewModel()
    val selectionViewModel: SongSelectionViewModel = koinViewModel()

    val uiState by viewModel.uiState.collectAsState()
    val sortInfo by viewModel.sortInfo.collectAsState()
    val currentFolderSongs by viewModel.currentFolderSongs.collectAsState()
    val isSelectionMode by selectionViewModel.isSelectionMode.collectAsState()
    val selectedSongUris by selectionViewModel.selectedSongUris.collectAsState()
    val swipeAnchorUri by selectionViewModel.swipeAnchorUri.collectAsState()
    val swipeSelectionLabel = stringResource(
        when {
            !isSelectionMode -> R.string.swipe_selection_enter_selection
            swipeAnchorUri == null -> R.string.swipe_selection_range_start
            else -> R.string.swipe_selection_range_end
        }
    )
    val swipeSelectionSecondaryLabel = if (!isSelectionMode) {
        stringResource(R.string.swipe_selection_range_start)
    } else {
        null
    }

    val folders = uiState.folders
    val folderTree = remember(folders) { buildFolderTree(folders) }
    val context = LocalContext.current

    var currentFolderId by rememberSaveable { mutableLongStateOf(ROOT_FOLDER_ID) }
    var folderContentTransition by remember { mutableStateOf<FolderContentTransition?>(null) }
    var isFabMenuExpanded by remember { mutableStateOf(false) }
    var savedPagerPage by rememberSaveable { mutableIntStateOf(FOLDER_TAB_INDEX) }
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = savedPagerPage,
        pageCount = { 2 },
    )
    var selectedSong by remember { mutableStateOf<SongEntity?>(null) }
    var showMenuSheet by remember { mutableStateOf(false) }
    var showDetailSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    // 对话框关闭动画期间仍要读到目录内容，因此引用在 show 置回 false 后保留，下次打开时替换。
    var folderToRemove by remember { mutableStateOf<FolderEntity?>(null) }
    var showRemoveFolderDialog by remember { mutableStateOf(false) }

    val currentFolder = remember(currentFolderId, folders) { folders.find { it.id == currentFolderId } }
    val currentNode = remember(currentFolderId, folderTree) { folderTree.nodeOf(currentFolderId) }
    val parentFolder = remember(currentNode, folderTree) {
        currentNode?.parentId?.let(folderTree::nodeOf)?.folder
    }
    val currentChildFolders = remember(currentFolderId, folderTree) {
        folderTree.childFoldersOf(currentFolderId)
    }
    // 目录切换后仓库流可能还停在上一个目录，先确认歌曲都属于当前目录再展示。
    val currentSongs = remember(currentFolder, currentFolderSongs) {
        if (currentFolder != null && currentFolderSongs.all { song -> song.folderId == currentFolder.id }) {
            currentFolderSongs
        } else {
            emptyList()
        }
    }
    val rootPathLabel = stringResource(R.string.folder_root_path)
    val currentBreadcrumbs = remember(currentFolderId, folderTree, rootPathLabel) {
        folderTree.breadcrumbsTo(currentFolderId, ROOT_FOLDER_ID, rootPathLabel)
    }

    LaunchedEffect(currentFolder?.id) {
        viewModel.setCurrentFolderId(currentFolder?.id)
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page -> savedPagerPage = page }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        uri?.let {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION

            try {
                context.contentResolver.takePersistableUriPermission(it, flags)
            } catch (e: SecurityException) {
                e.printStackTrace()
            }

            val path = UriUtils.getFileAbsolutePath(context, it) ?: it.toString()

            viewModel.addFolder(path = path, treeUri = it.toString())
        }
    }

    val topAppBarScrollBehavior = rememberPageScrollBehavior()

    fun navigateToFolder(folderId: Long, forward: Boolean) {
        if (folderId != currentFolderId) {
            folderContentTransition = FolderContentTransition(
                fromFolderId = currentFolderId,
                toFolderId = folderId,
                forward = forward,
            )
        }
        currentFolderId = folderId
    }

    fun removeFolder(folder: FolderEntity) {
        viewModel.deleteFolder(folder)
        if (folder.id == currentFolderId) {
            navigateToFolder(parentFolder?.id ?: ROOT_FOLDER_ID, forward = false)
        }
    }

    BackHandler(enabled = isSelectionMode || currentFolder != null) {
        when {
            isFabMenuExpanded -> isFabMenuExpanded = false
            isSelectionMode -> selectionViewModel.exitSelectionMode()
            currentFolder != null ->
                navigateToFolder(parentFolder?.id ?: ROOT_FOLDER_ID, forward = false)
        }
    }

    val folderTitle = if (currentFolderId == ROOT_FOLDER_ID) {
        stringResource(R.string.folder_manager_title)
    } else {
        currentFolder?.path?.folderDisplayName() ?: stringResource(R.string.folder_manager_title)
    }
    val navigateUpAction: () -> Unit = {
        if (currentFolder != null) {
            navigateToFolder(parentFolder?.id ?: ROOT_FOLDER_ID, forward = false)
        } else {
            navigator.navigateUp()
        }
    }
    val allCurrentSongsSelected =
        currentSongs.isNotEmpty() && selectedSongUris.containsAll(currentSongs.map { it.uri })
    val selectionState = if (isSelectionMode) {
        SelectionTopBarState(
            title = stringResource(R.string.selection_mode_selected_count, selectedSongUris.size),
            allSelected = allCurrentSongsSelected,
            onClose = { selectionViewModel.exitSelectionMode() },
            onToggleAll = {
                if (allCurrentSongsSelected) selectionViewModel.deselectAll()
                else selectionViewModel.selectAll(currentSongs)
            },
        )
    } else {
        null
    }
    val showSortAction =
        currentFolder != null && pagerState.currentPage == SONG_TAB_INDEX && currentSongs.isNotEmpty()

    // 再次选择当前排序方式时切换升降序，其余情况从升序开始。
    fun onSortSelected(sortType: SongSortBy) {
        val isCurrent = sortInfo.sortBy == sortType
        val order = if (isCurrent && sortInfo.order == SortOrder.ASC) SortOrder.DESC else SortOrder.ASC
        viewModel.onSortChange(SongSortInfo(sortBy = sortType, order = order))
    }

    val presentationState = FolderManagerPresentationState(
        title = folderTitle,
        isRoot = currentFolderId == ROOT_FOLDER_ID,
        breadcrumbs = currentBreadcrumbs,
        folderCount = currentChildFolders.size,
        songCount = currentSongs.size,
        error = uiState.error,
        foldersLabel = stringResource(R.string.folder_tab_folders),
        songsLabel = stringResource(R.string.folder_tab_songs),
        selectedTab = pagerState.currentPage,
        isSelectionMode = isSelectionMode,
        currentSongs = currentSongs,
        selectedSongUris = selectedSongUris,
        sortInfo = sortInfo,
        showSortAction = showSortAction,
        selection = selectionState,
        folderToRemove = folderToRemove,
        showRemoveFolderDialog = showRemoveFolderDialog,
    )
    val folderContent: @Composable (Modifier) -> Unit = { modifier ->
        FolderContentPager(
            currentFolderId = currentFolderId,
            currentFolderSongs = currentSongs,
            transition = folderContentTransition,
            pagerState = pagerState,
            onTransitionFinished = { folderContentTransition = null },
            modifier = modifier.fillMaxWidth(),
        ) { page, snapshot, layerModifier ->
            when (page) {
                FOLDER_TAB_INDEX -> FolderChildrenPage(
                    active = page == pagerState.currentPage && snapshot.folderId == currentFolderId,
                    folders = folderTree.childFoldersOf(snapshot.folderId),
                    folderTree = folderTree,
                    scanningFolderIds = uiState.scanningFolderIds,
                    queuedFolderIds = uiState.queuedFolderIds,
                    isSelectionMode = isSelectionMode,
                    topAppBarScrollBehavior = topAppBarScrollBehavior,
                    onFolderClick = { folder -> navigateToFolder(folder.id, forward = true) },
                    onDeleteFolder = { folder ->
                        folderToRemove = folder
                        showRemoveFolderDialog = true
                    },
                    onRefreshFolder = viewModel::refreshFolder,
                    onIgnoredChange = viewModel::setFolderIgnored,
                    modifier = layerModifier,
                )

                else -> FolderSongsPage(
                    active = page == pagerState.currentPage && snapshot.folderId == currentFolderId,
                    songs = snapshot.songs,
                    isSelectionMode = isSelectionMode,
                    selectedSongUris = selectedSongUris,
                    swipeSelectionLabel = swipeSelectionLabel,
                    swipeSelectionSecondaryLabel = swipeSelectionSecondaryLabel,
                    topAppBarScrollBehavior = topAppBarScrollBehavior,
                    onSongClick = { song ->
                        navigator.navigate(EditMetadataDestination(songFileUri = song.uri))
                    },
                    onToggleSelection = { song ->
                        selectionViewModel.toggleSelection(song.uri)
                    },
                    onSwipeSelection = { song ->
                        selectionViewModel.swipeSelect(song, snapshot.songs)
                    },
                    onShowSongMenu = { song ->
                        selectedSong = song
                        showMenuSheet = true
                    },
                    modifier = layerModifier,
                )
            }
        }

        SongActionSheets(
            selectedSong = selectedSong,
            showMenuSheet = showMenuSheet,
            showDetailSheet = showDetailSheet,
            showDeleteDialog = showDeleteDialog,
            showRenameDialog = showRenameDialog,
            onDismissMenu = { showMenuSheet = false },
            onDismissMenuFinished = {
                if (!showMenuSheet && !showDetailSheet && !showDeleteDialog && !showRenameDialog) {
                    selectedSong = null
                }
            },
            onDismissDetail = { showDetailSheet = false },
            onDismissDelete = { showDeleteDialog = false },
            onDismissRename = { showRenameDialog = false },
            onShowDetail = { showDetailSheet = true },
            onShowDelete = { showDeleteDialog = true },
            onShowRename = { showRenameDialog = true },
            onPlay = { song -> selectionViewModel.play(context, song) },
            onDelete = { song -> selectionViewModel.delete(song) },
            onRename = { song, newFileName -> selectionViewModel.renameSong(song, newFileName) },
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (LocalUiEngine.current) {
            UiEngine.SALT -> FolderManagerSalt(
                state = presentationState,
                onBack = navigateUpAction,
                onAddFolder = { folderPickerLauncher.launch(null) },
                onBreadcrumbClick = { folderId -> navigateToFolder(folderId, forward = false) },
                onTabSelected = { index -> scope.launch { pagerState.animateScrollToPage(index) } },
                onSortSelected = ::onSortSelected,
                onDismissRemove = { showRemoveFolderDialog = false },
                onConfirmRemove = {
                    showRemoveFolderDialog = false
                    folderToRemove?.let(::removeFolder)
                },
                content = folderContent,
            )

            UiEngine.MIUIX -> FolderManagerMiuix(
                state = presentationState,
                scrollBehavior = topAppBarScrollBehavior,
                onBack = navigateUpAction,
                onAddFolder = { folderPickerLauncher.launch(null) },
                onBreadcrumbClick = { folderId -> navigateToFolder(folderId, forward = false) },
                onTabSelected = { index -> scope.launch { pagerState.animateScrollToPage(index) } },
                onSortSelected = ::onSortSelected,
                onSelectAll = selectionViewModel::selectAll,
                onDeselectAll = selectionViewModel::deselectAll,
                onExitSelection = selectionViewModel::exitSelectionMode,
                onDismissRemove = { showRemoveFolderDialog = false },
                onConfirmRemove = {
                    showRemoveFolderDialog = false
                    folderToRemove?.let(::removeFolder)
                },
                content = folderContent,
            )
        }

        SongBatchSelectionActions(
            navigator = navigator,
            songs = currentSongs,
            show = isSelectionMode && pagerState.currentPage == SONG_TAB_INDEX && currentSongs.isNotEmpty(),
            expanded = isFabMenuExpanded,
            selectedSongUris = selectedSongUris,
            onExpandedChange = { isFabMenuExpanded = it },
            onSetSelectionUris = selectionViewModel::setSelectionUris,
            onBatchDelete = selectionViewModel::batchDelete,
            onBatchShare = selectionViewModel::batchShare,
        )
    }
}

internal data class FolderManagerPresentationState(
    val title: String,
    val isRoot: Boolean,
    val breadcrumbs: List<FolderBreadcrumb>,
    val folderCount: Int,
    val songCount: Int,
    val error: String?,
    val foldersLabel: String,
    val songsLabel: String,
    val selectedTab: Int,
    val isSelectionMode: Boolean,
    val currentSongs: List<SongEntity>,
    val selectedSongUris: Set<String>,
    val sortInfo: SongSortInfo,
    val showSortAction: Boolean,
    val selection: SelectionTopBarState?,
    val folderToRemove: FolderEntity?,
    val showRemoveFolderDialog: Boolean,
)
