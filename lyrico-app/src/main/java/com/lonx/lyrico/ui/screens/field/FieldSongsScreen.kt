package com.lonx.lyrico.ui.screens.field

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.entity.SongEntity
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.bar.SelectionTopBarState
import com.lonx.lyrico.ui.components.bar.SongSelectionTopAppBar
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.library.EmptyStateKind
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.SelectableLibraryItem
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.components.song.SongActionSheets
import com.lonx.lyrico.ui.components.song.SongListItemActions
import com.lonx.lyrico.ui.components.song.SongListItemContent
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
import org.koin.core.parameter.parametersOf


@Composable
@Destination<RootGraph>(route = "field_songs")
fun FieldSongsScreen(
    navigator: DestinationsNavigator,
    fieldCode: String,
    component: Boolean = false,
) {
    val viewModel: FieldSongsViewModel = koinViewModel(parameters = { parametersOf(fieldCode, component) })
    val selectionViewModel: SongSelectionViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val customTagTitle by viewModel.customTagTitle.collectAsStateWithLifecycle()
    val isSelectionMode by selectionViewModel.isSelectionMode.collectAsStateWithLifecycle()
    val selectedSongUris by selectionViewModel.selectedSongUris.collectAsStateWithLifecycle()
    val swipeAnchorUri by selectionViewModel.swipeAnchorUri.collectAsStateWithLifecycle()
    val pagerState = androidx.compose.foundation.pager.rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()
    val selectedTab = pagerState.targetPage
    val songs = if (selectedTab == 0) uiState.songsWithField else uiState.songsWithoutField
    val scrollBehavior = rememberPageScrollBehavior()
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    var selectedSong by remember { mutableStateOf<SongEntity?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    var showDetail by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    val title = when {
        component -> stringResource(R.string.group_replay_gain)
        viewModel.field?.custom == true -> customTagTitle
        viewModel.field != null -> stringResource(viewModel.field.titleRes)
        else -> stringResource(R.string.edit_field_view_songs)
    }
    val tabLabels = listOf(
        stringResource(R.string.edit_field_songs_with),
        stringResource(R.string.edit_field_songs_without),
    )
    val swipeLabel = stringResource(when {
        !isSelectionMode -> R.string.swipe_selection_enter_selection
        swipeAnchorUri == null -> R.string.swipe_selection_range_start
        else -> R.string.swipe_selection_range_end
    })
    val swipeSecondaryLabel = if (!isSelectionMode) stringResource(R.string.swipe_selection_range_start) else null
    val allSelected = songs.isNotEmpty() && selectedSongUris.containsAll(songs.map { it.uri })

    BackHandler(enabled = isSelectionMode) {
        if (expanded) expanded = false else selectionViewModel.exitSelectionMode()
    }

    val selectionState = if (isSelectionMode) {
        SelectionTopBarState(
            title = stringResource(R.string.selection_mode_selected_count, selectedSongUris.size),
            allSelected = allSelected,
            onClose = {
                expanded = false
                selectionViewModel.exitSelectionMode()
            },
            onToggleAll = {
                if (allSelected) selectionViewModel.deselectAll()
                else selectionViewModel.selectAll(songs)
            },
        )
    } else {
        null
    }
    val presentationState = FieldSongsPresentationState(
        title = title,
        tabLabels = tabLabels,
        songsWithField = uiState.songsWithField,
        songsWithoutField = uiState.songsWithoutField,
        isLoading = uiState.isLoading,
        loadFailed = uiState.loadFailed,
        isSelectionMode = isSelectionMode,
        selectedSongUris = selectedSongUris,
        swipeLabel = swipeLabel,
        swipeSecondaryLabel = swipeSecondaryLabel,
        selection = selectionState,
    )
    val actions = FieldSongsActions(
        onBack = { navigator.popBackStack() },
        onRefresh = viewModel::refresh,
        onOpenSong = { song -> navigator.navigate(EditMetadataDestination(songFileUri = song.uri)) },
        onToggleSelection = { song -> selectionViewModel.toggleSelection(song.uri) },
        onSwipeSelection = { song, pageSongs -> selectionViewModel.swipeSelect(song, pageSongs) },
        onShowMenu = { song ->
            selectedSong = song
            showMenu = true
        },
        onSelectAll = selectionViewModel::selectAll,
        onDeselectAll = selectionViewModel::deselectAll,
        onExitSelection = {
            expanded = false
            selectionViewModel.exitSelectionMode()
        },
        onTabSelected = { index -> scope.launch { pagerState.animateScrollToPage(index) } },
    )

    Box(Modifier.fillMaxSize()) {
        when (LocalUiEngine.current) {
            UiEngine.SALT -> FieldSongsSalt(
                state = presentationState,
                actions = actions,
                pagerState = pagerState,
            )

            UiEngine.MIUIX -> FieldSongsMiuix(
                state = presentationState,
                actions = actions,
                pagerState = pagerState,
                scrollBehavior = scrollBehavior,
            )
        }

        SongActionSheets(
            selectedSong = selectedSong,
            showMenuSheet = showMenu,
            showDetailSheet = showDetail,
            showDeleteDialog = showDelete,
            showRenameDialog = showRename,
            onDismissMenu = { showMenu = false },
            onDismissMenuFinished = {},
            onDismissDetail = { showDetail = false },
            onDismissDelete = { showDelete = false },
            onDismissRename = { showRename = false },
            onShowDetail = { showDetail = true },
            onShowDelete = { showDelete = true },
            onShowRename = { showRename = true },
            onPlay = { selectionViewModel.play(context, it) },
            onDelete = { showDelete = false; selectionViewModel.delete(it) },
            onRename = { song, name -> showRename = false; selectionViewModel.renameSong(song, name) },
        )
        SongBatchSelectionActions(
            navigator = navigator,
            songs = uiState.allSongs,
            show = isSelectionMode && !uiState.isLoading,
            expanded = expanded,
            selectedSongUris = selectedSongUris,
            onExpandedChange = { expanded = it },
            onSetSelectionUris = selectionViewModel::setSelectionUris,
            onBatchDelete = selectionViewModel::batchDelete,
            onBatchShare = selectionViewModel::batchShare,
        )
    }
}

internal data class FieldSongsPresentationState(
    val title: String,
    val tabLabels: List<String>,
    val songsWithField: List<SongEntity>,
    val songsWithoutField: List<SongEntity>,
    val isLoading: Boolean,
    val loadFailed: Boolean,
    val isSelectionMode: Boolean,
    val selectedSongUris: Set<String>,
    val swipeLabel: String,
    val swipeSecondaryLabel: String?,
    val selection: SelectionTopBarState?,
)

internal data class FieldSongsActions(
    val onBack: () -> Unit,
    val onRefresh: () -> Unit,
    val onOpenSong: (SongEntity) -> Unit,
    val onToggleSelection: (SongEntity) -> Unit,
    val onSwipeSelection: (SongEntity, List<SongEntity>) -> Unit,
    val onShowMenu: (SongEntity) -> Unit,
    val onSelectAll: (List<SongEntity>) -> Unit,
    val onDeselectAll: () -> Unit,
    val onExitSelection: () -> Unit,
    val onTabSelected: (Int) -> Unit,
)

/** 两个字段结果页共用分页协调；主题实现只提供每页布局与滚动样式。 */
@Composable
internal fun FieldSongsPager(
    pagerState: PagerState,
    modifier: Modifier = Modifier,
    pageContent: @Composable (page: Int) -> Unit,
) {
    HorizontalPager(
        state = pagerState,
        userScrollEnabled = false,
        modifier = modifier,
        verticalAlignment = Alignment.Top,
    ) { page -> pageContent(page) }
}

@Composable
internal fun FieldSongsSongItem(
    song: SongEntity,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    swipeLabel: String,
    swipeSecondaryLabel: String?,
    onClick: () -> Unit,
    onToggleSelection: () -> Unit,
    onSwipeSelection: () -> Unit,
    onShowMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SelectableLibraryItem(
        itemKey = song.uri,
        modifier = modifier,
        isSelectionMode = isSelectionMode,
        isSelected = isSelected,
        swipeSelectionLabel = swipeLabel,
        swipeSelectionSecondaryLabel = swipeSecondaryLabel,
        onClick = onClick,
        onToggleSelection = onToggleSelection,
        onSwipeSelection = onSwipeSelection,
    ) {
        SongListItemContent(
            song = song,
            trailingContent = {
                Box(Modifier.padding(end = 8.dp)) {
                    SongListItemActions(
                        isSelectionMode = isSelectionMode,
                        isSelected = isSelected,
                        onToggleSelection = onToggleSelection,
                        onShowMenu = onShowMenu,
                    )
                }
            }
        )
    }
}
