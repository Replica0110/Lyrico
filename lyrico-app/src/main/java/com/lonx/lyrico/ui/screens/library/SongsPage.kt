package com.lonx.lyrico.ui.screens.library

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.entity.SongEntity
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.library.SongSortBy
import com.lonx.lyrico.data.song.library.SortOrder
import com.lonx.lyrico.platform.storage.UriUtils
import com.lonx.lyrico.ui.components.bar.AlphabetSideBar
import com.lonx.lyrico.ui.components.bar.rememberAlphabetSideBarScrollController
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.library.EmptyStateKind
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.LocalLibraryBottomContentPadding
import com.lonx.lyrico.ui.components.library.SelectableLibraryItem
import com.lonx.lyrico.ui.components.library.libraryOverlayInsets
import com.lonx.lyrico.ui.components.library.libraryScrollbarOverlay
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.components.scaffold.scaffoldTopHorizontalPadding
import com.lonx.lyrico.ui.components.song.LibraryScanProgressText
import com.lonx.lyrico.ui.components.song.SongActionSheets
import com.lonx.lyrico.ui.components.song.SongListItemActions
import com.lonx.lyrico.ui.components.song.SongListItemContent
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.generated.destinations.EditMetadataDestination
import com.ramcosta.composedestinations.generated.destinations.LocalSearchDestination
import com.ramcosta.composedestinations.generated.destinations.SettingsDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import my.nanihadesuka.compose.InternalLazyColumnScrollbar
import my.nanihadesuka.compose.ScrollbarSelectionMode
import my.nanihadesuka.compose.ScrollbarSettings
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.viewmodel.koinActivityViewModel

@Composable
fun SongsPage(
    navigator: DestinationsNavigator,
    modifier: Modifier = Modifier
) {
    val viewModel: SongListViewModel = koinActivityViewModel()
    val selectionViewModel: SongSelectionViewModel = koinViewModel()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()

    val sortInfo by viewModel.sortInfo.collectAsState()
    val songs by viewModel.songs.collectAsState()
    val isSelectionMode by selectionViewModel.isSelectionMode.collectAsState(initial = false)
    val selectedSongUris by selectionViewModel.selectedSongUris.collectAsState()
    val allSongsSelected = songs.isNotEmpty() && selectedSongUris.containsAll(songs.map { it.uri })
    val swipeAnchorUri by selectionViewModel.swipeAnchorUri.collectAsState(initial = null)
    val swipeSelectionLabel = stringResource(
        if (!isSelectionMode) {
            R.string.swipe_selection_enter_selection
        } else if (swipeAnchorUri == null) {
            R.string.swipe_selection_range_start
        } else {
            R.string.swipe_selection_range_end
        }
    )
    val swipeSelectionSecondaryLabel = if (!isSelectionMode) {
        stringResource(R.string.swipe_selection_range_start)
    } else {
        null
    }
    val hasFolders by viewModel.hasFolders.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val alphabetScrollController = rememberAlphabetSideBarScrollController(listState)
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showMenuSheet by remember { mutableStateOf(false) }
    var showDetailSheet by remember { mutableStateOf(false) }
    var selectedSong by remember { mutableStateOf<SongEntity?>(null) }

    LaunchedEffect(Unit) {
        viewModel.clearSearch()
    }

    val context = LocalContext.current
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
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
            viewModel.addSafFolderAndRefresh(
                path = path,
                treeUri = it.toString()
            )
        }
    }
    val sectionIndexMap = remember(songs, sortInfo) {
        val map = mutableMapOf<String, Int>()
        if (sortInfo.sortBy.supportsIndex) {
            songs.forEachIndexed { index, song ->
                val key = song.sectionKey(sortInfo.sortBy)
                if (!map.containsKey(key)) {
                    map[key] = index
                }
            }
        }
        map
    }
    val sections = remember(sortInfo.order) {
        if (sortInfo.order == SortOrder.ASC) {
            SECTIONS_ASC
        } else {
            SECTIONS_DESC
        }
    }
    val enableIndex = sections.isNotEmpty() && sortInfo.sortBy.supportsIndex

    val refreshTexts = listOf(
        stringResource(R.string.pull_to_refresh),
        stringResource(R.string.release_to_refresh),
        stringResource(R.string.refreshing),
        stringResource(R.string.refresh_success)
    )
    val pageContent: @Composable (PaddingValues, LibraryPageContent) -> Unit = { paddingValues, appearance ->
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            if (songs.isEmpty()) {
                val scanProgress = scanState.progress
                Box(
                    modifier = Modifier
                        .padding(scaffoldTopHorizontalPadding(paddingValues))
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        scanProgress != null -> {
                            LibraryScanProgressText(progress = scanProgress)
                        }

                        !hasFolders -> {
                            IllustratedEmptyState(
                                kind = EmptyStateKind.Songs,
                                title = stringResource(R.string.song_list_empty_title),
                                icon = LucideIcons.FolderPlus,
                                actionText = stringResource(R.string.action_add_folder),
                                onAction = { folderPickerLauncher.launch(null) },
                            )
                        }

                        else -> {
                            IllustratedEmptyState(
                                kind = EmptyStateKind.Songs,
                                title = stringResource(R.string.empty_songs_title),
                                icon = LucideIcons.RefreshCw,
                                actionText = stringResource(R.string.refresh),
                                onAction = { viewModel.refreshSongs() },
                            )
                        }
                    }
                }
            } else {
                appearance.Refresh(
                    isRefreshing = scanState.isScanning,
                    onRefresh = { viewModel.refreshSongs() },
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = paddingValues.calculateTopPadding()),
                    refreshTexts = refreshTexts
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .then(appearance.scrollModifier())
                            .fillMaxHeight(),
                        state = listState,
                        overscrollEffect = appearance.overscrollEffect(),
                        contentPadding = scaffoldContentPadding(
                            paddingValues = paddingValues,
                            bottomExtra = LocalLibraryBottomContentPadding.current,
                        ),
                    ) {
                        items(
                            items = songs,
                            key = { song ->
                                song.uri.takeIf { it.isNotBlank() && it != "0" }
                                    ?: "song-${song.id}"
                            }
                        ) { song ->
                            SelectableLibraryItem(
                                itemKey = song.uri,
                                modifier = Modifier.animateItem(),
                                isSelectionMode = isSelectionMode,
                                isSelected = selectedSongUris.contains(song.uri),
                                swipeSelectionLabel = swipeSelectionLabel,
                                swipeSelectionSecondaryLabel = swipeSelectionSecondaryLabel,
                                onClick = {
                                    navigator.navigate(EditMetadataDestination(songFileUri = song.uri))
                                },
                                onToggleSelection = {
                                    selectionViewModel.toggleSelection(song.uri)
                                },
                                onSwipeSelection = {
                                    selectionViewModel.swipeSelect(song, songs)
                                }
                            ) {
                                SongListItemContent(
                                    song = song,
                                    trailingContent = {
                                        Box(modifier = Modifier.padding(end = 8.dp)) {
                                            SongListItemActions(
                                                isSelectionMode = isSelectionMode,
                                                isSelected = selectedSongUris.contains(song.uri),
                                                onToggleSelection = {
                                                    selectionViewModel.toggleSelection(song.uri)
                                                },
                                                onShowMenu = {
                                                    showMenuSheet = true
                                                    selectedSong = song
                                                }
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
            if (!enableIndex && songs.isNotEmpty()) {
                InternalLazyColumnScrollbar(
                    state = listState,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .libraryScrollbarOverlay(paddingValues = paddingValues),
                    settings = ScrollbarSettings.Default.copy(
                        alwaysShowScrollbar = true,
                        selectionMode = ScrollbarSelectionMode.Full,
                        thumbUnselectedColor = appearance.scrollbarColor(),
                        thumbSelectedColor = appearance.scrollbarColor(),
                    ),
                )
            }
            if (enableIndex && songs.isNotEmpty()) {
                AlphabetSideBar(
                    sections = sections,
                    sectionIndexMap = sectionIndexMap,
                    order = sortInfo.order,
                    scrollController = alphabetScrollController,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .libraryOverlayInsets(
                            paddingValues = paddingValues,
                            extraTop = 16.dp,
                            extraBottom = 16.dp,
                        )
                        .fillMaxHeight()
                )
            }
        }
    }

    when (LocalUiEngine.current) {
        UiEngine.SALT -> SongsPageSalt(
            title = stringResource(R.string.song_list_title),
            subtitle = stringResource(R.string.song_count, songs.size),
            songs = songs,
            sortInfo = sortInfo,
            isSelectionMode = isSelectionMode,
            selectedSongUris = selectedSongUris,
            allSongsSelected = allSongsSelected,
            onSettings = { navigator.navigate(SettingsDestination()) },
            onSearch = { navigator.navigate(LocalSearchDestination) },
            onSortChange = viewModel::onSortChange,
            onSelectAll = { selectionViewModel.selectAll(songs) },
            onDeselectAll = selectionViewModel::deselectAll,
            onExitSelection = selectionViewModel::exitSelectionMode,
            content = pageContent,
        )

        UiEngine.MIUIX -> SongsPageMiuix(
            title = stringResource(R.string.song_list_title),
            subtitle = stringResource(R.string.song_count, songs.size),
            songs = songs,
            sortInfo = sortInfo,
            isSelectionMode = isSelectionMode,
            selectedSongUris = selectedSongUris,
            isContentScrolled = { listState.canScrollBackward },
            onSettings = { navigator.navigate(SettingsDestination()) },
            onSearch = { navigator.navigate(LocalSearchDestination) },
            onSortChange = viewModel::onSortChange,
            onSelectAll = selectionViewModel::selectAll,
            onDeselectAll = selectionViewModel::deselectAll,
            onExitSelection = selectionViewModel::exitSelectionMode,
            content = pageContent,
        )
    }

    SongActionSheets(
        selectedSong = selectedSong,
        showMenuSheet = showMenuSheet,
        showDetailSheet = showDetailSheet,
        showDeleteDialog = showDeleteDialog,
        showRenameDialog = showRenameDialog,
        onDismissMenu = { showMenuSheet = false },
        onDismissMenuFinished = { if (!showMenuSheet && !showDetailSheet && !showDeleteDialog && !showRenameDialog) selectedSong = null },
        onDismissDetail = { showDetailSheet = false },
        onDismissDelete = { showDeleteDialog = false },
        onDismissRename = { showRenameDialog = false },
        onShowDetail = { showDetailSheet = true },
        onShowDelete = { showDeleteDialog = true },
        onShowRename = { showRenameDialog = true },
        onPlay = { song ->
            selectionViewModel.play(context, song)
        },
        onDelete = { song ->
            selectionViewModel.delete(song)
        },
        onRename = { song, newFileName ->
            selectionViewModel.renameSong(song, newFileName)
        }
    )
}

private fun SongEntity.sectionKey(sortBy: SongSortBy): String {
    return when (sortBy) {
        SongSortBy.ARTISTS -> artistGroupKey
        SongSortBy.ALBUM -> albumGroupKey
        else -> titleGroupKey
    }
}
