package com.lonx.lyrico.ui.screens.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.search.SearchSourceTabStyle
import com.lonx.lyrico.ui.components.bar.SelectionTopBarState
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.song.SongActionSheets
import com.lonx.lyrico.ui.components.tabs.SourcePillTab
import com.lonx.lyrico.ui.components.tabs.SourcePillTabRow
import com.lonx.lyrico.ui.screens.batch.SongBatchSelectionActions
import com.lonx.lyrico.ui.screens.library.SongSelectionViewModel
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.AlbumDetailDestination
import com.ramcosta.composedestinations.generated.destinations.ArtistDetailDestination
import com.ramcosta.composedestinations.generated.destinations.EditMetadataDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@Composable
@Destination<RootGraph>(route = "local_search")
fun LocalSearchScreen(navigator: DestinationsNavigator) {
    val viewModel: LocalSearchViewModel = koinViewModel()
    val selectionViewModel: SongSelectionViewModel = koinViewModel()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lyricSearchEnabled by viewModel.lyricSearchEnabled.collectAsStateWithLifecycle()
    val isSelectionMode by selectionViewModel.isSelectionMode.collectAsStateWithLifecycle()
    val selectedSongUris by selectionViewModel.selectedSongUris.collectAsStateWithLifecycle()
    val swipeAnchorUri by selectionViewModel.swipeAnchorUri.collectAsStateWithLifecycle()
    val swipeSelectionLabel = stringResource(
        if (!isSelectionMode) R.string.swipe_selection_enter_selection
        else if (swipeAnchorUri == null) R.string.swipe_selection_range_start
        else R.string.swipe_selection_range_end
    )
    val swipeSelectionSecondaryLabel = if (!isSelectionMode) stringResource(R.string.swipe_selection_range_start) else null
    val topAppBarScrollBehavior = rememberPageScrollBehavior()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val searchTabs = LocalSearchTab.entries.filter { it != LocalSearchTab.Lyrics || lyricSearchEnabled == true }
    val pagerState = rememberPagerState(pageCount = { searchTabs.size })
    LaunchedEffect(searchTabs) { if (pagerState.currentPage >= searchTabs.size) pagerState.scrollToPage(0) }
    var isFabMenuExpanded by remember { mutableStateOf(false) }
    var selectedSong by remember { mutableStateOf<SongListRow?>(null) }
    var showMenuSheet by remember { mutableStateOf(false) }
    var showDetailSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    val salt = LocalUiEngine.current == UiEngine.SALT
    val currentTab = searchTabs.getOrElse(pagerState.targetPage) { LocalSearchTab.All }
    val visibleSongs = visibleSongsForTab(currentTab, uiState, searchQuery)
    val searchState = rememberTextFieldState(initialText = searchQuery)
    LaunchedEffect(searchState) {
        snapshotFlow { searchState.text.toString() }.distinctUntilChanged().collectLatest(viewModel::onQueryChange)
    }
    LaunchedEffect(isSelectionMode, currentTab) {
        if (isSelectionMode && visibleSongs.isEmpty()) selectionViewModel.exitSelectionMode()
    }
    BackHandler(enabled = isSelectionMode) {
        if (isFabMenuExpanded) isFabMenuExpanded = false else selectionViewModel.exitSelectionMode()
    }
    val allVisibleSongsSelected = visibleSongs.isNotEmpty() && selectedSongUris.containsAll(visibleSongs.map { it.uri })
    val saltSelectionState = if (salt && isSelectionMode) {
        SelectionTopBarState(
            title = stringResource(R.string.selection_mode_selected_count, selectedSongUris.size),
            allSelected = allVisibleSongsSelected,
            onClose = { selectionViewModel.exitSelectionMode() },
            onToggleAll = {
                if (allVisibleSongsSelected) selectionViewModel.deselectAll() else selectionViewModel.selectAll(visibleSongs)
            },
        )
    } else null
    val onArtistClick = { artist: com.lonx.lyrico.data.db.entity.ArtistEntity ->
        selectionViewModel.exitSelectionMode()
        navigator.navigate(ArtistDetailDestination(artistId = artist.id))
    }
    val onAlbumClick = { album: com.lonx.lyrico.data.db.entity.AlbumEntity ->
        selectionViewModel.exitSelectionMode()
        navigator.navigate(AlbumDetailDestination(albumId = album.id))
    }
    val onSongClick = { song: SongListRow ->
        selectionViewModel.exitSelectionMode()
        navigator.navigate(EditMetadataDestination(songFileUri = song.uri))
    }
    val onShowSongMenu: (SongListRow) -> Unit = { song -> selectedSong = song; showMenuSheet = true }
    val pages: @Composable (PaddingValues) -> Unit = { contentPaddingValues ->
        LocalSearchPages(
            pagerState = pagerState,
            searchTabs = searchTabs,
            uiState = uiState,
            searchQuery = searchQuery,
            isSelectionMode = isSelectionMode,
            selectedSongUris = selectedSongUris,
            swipeSelectionLabel = swipeSelectionLabel,
            swipeSelectionSecondaryLabel = swipeSelectionSecondaryLabel,
            topAppBarScrollBehavior = topAppBarScrollBehavior,
            contentPaddingValues = contentPaddingValues,
            salt = salt,
            onArtistClick = onArtistClick,
            onAlbumClick = onAlbumClick,
            onSongClick = onSongClick,
            onToggleSelection = { song -> selectionViewModel.toggleSelection(song.uri) },
            onSwipeSelection = { song, pageSongs -> selectionViewModel.swipeSelect(song, pageSongs) },
            onShowSongMenu = onShowSongMenu
        )
    }
    val shell: @Composable (TextFieldState) -> Unit = { state ->
        if (salt) {
            LocalSearchSaltShell(
                title = stringResource(R.string.local_search_title),
                selection = saltSelectionState,
                onBack = { navigator.popBackStack() },
                isSelectionMode = isSelectionMode,
                searchState = state,
                onSearch = viewModel::onQueryChange,
                searchTabs = searchTabs,
                tabsReady = lyricSearchEnabled != null,
                pagerState = pagerState,
                onTabSelected = { index -> scope.launch { pagerState.animateScrollToPage(index) } },
                pages = pages
            )
        } else {
            LocalSearchMiuixShell(
                title = stringResource(R.string.local_search_title),
                isSelectionMode = isSelectionMode,
                visibleSongs = visibleSongs,
                selectedSongUris = selectedSongUris,
                selectionViewModel = selectionViewModel,
                topAppBarScrollBehavior = topAppBarScrollBehavior,
                onBack = { navigator.popBackStack() },
                searchState = state,
                onSearch = viewModel::onQueryChange,
                searchTabs = searchTabs,
                tabsReady = lyricSearchEnabled != null,
                pagerState = pagerState,
                onTabSelected = { index -> scope.launch { pagerState.animateScrollToPage(index) } },
                pages = pages
            )
        }
    }
    Box(Modifier.fillMaxSize()) {
        shell(searchState)
        SongBatchSelectionActions(
            navigator = navigator,
            songs = visibleSongs,
            show = isSelectionMode,
            expanded = isFabMenuExpanded,
            selectedSongUris = selectedSongUris,
            onExpandedChange = { isFabMenuExpanded = it },
            onSetSelectionUris = selectionViewModel::setSelectionUris,
            onBatchDelete = selectionViewModel::batchDelete,
            onBatchShare = selectionViewModel::batchShare
        )
        SongActionSheets(
            selectedSong = selectedSong,
            showMenuSheet = showMenuSheet,
            showDetailSheet = showDetailSheet,
            showDeleteDialog = showDeleteDialog,
            showRenameDialog = showRenameDialog,
            onDismissMenu = { showMenuSheet = false },
            onDismissMenuFinished = {
                if (!showMenuSheet && !showDetailSheet && !showDeleteDialog && !showRenameDialog) selectedSong = null
            },
            onDismissDetail = { showDetailSheet = false },
            onDismissDelete = { showDeleteDialog = false },
            onDismissRename = { showRenameDialog = false },
            onShowDetail = { showDetailSheet = true },
            onShowDelete = { showDeleteDialog = true },
            onShowRename = { showRenameDialog = true },
            onPlay = { song -> selectionViewModel.play(context, song) },
            onDelete = { song -> selectionViewModel.delete(song) },
            onRename = { song, newFileName -> selectionViewModel.renameSong(song, newFileName) }
        )
    }
}

@Composable
internal fun LocalSearchPillTabRow(
    tabs: List<LocalSearchTab>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    ready: Boolean = true,
) {
    SourcePillTabRow(
        tabs = tabs.map { SourcePillTab(label = stringResource(it.labelRes)) },
        selectedTabIndex = selectedTabIndex,
        tabStyle = SearchSourceTabStyle.TEXT_ONLY,
        onTabSelected = onTabSelected,
        modifier = modifier.then(
            if (ready) Modifier else Modifier.graphicsLayer { alpha = 0f }.clearAndSetSemantics {},
        ),
        enabled = ready,
    )
}
