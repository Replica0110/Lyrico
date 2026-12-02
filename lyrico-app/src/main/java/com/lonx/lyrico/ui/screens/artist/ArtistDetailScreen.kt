package com.lonx.lyrico.ui.screens.artist

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.audiotag.model.AudioPictureType
import com.lonx.lyrico.R
import com.lonx.lyrico.data.artwork.CoverCandidate
import com.lonx.lyrico.data.db.entity.AlbumEntity
import com.lonx.lyrico.data.db.entity.SongEntity
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.album.AlbumListItem
import com.lonx.lyrico.ui.components.bar.SelectionTopBarState
import com.lonx.lyrico.ui.components.bar.SongSelectionTopAppBar
import com.lonx.lyrico.ui.components.button.AppIconButton
import com.lonx.lyrico.ui.components.cover.CoverImage
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.image.ImageViewer
import com.lonx.lyrico.ui.components.library.AlbumActionBottomSheet
import com.lonx.lyrico.ui.components.library.EmptyStateKind
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.SelectableLibraryItem
import com.lonx.lyrico.ui.components.poster.ArtistPosterActionsSheet
import com.lonx.lyrico.ui.components.poster.viewerItem
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.pageScroll
import com.lonx.lyrico.ui.components.scaffold.scaffoldTopHorizontalPadding
import com.lonx.lyrico.ui.components.song.SongActionSheets
import com.lonx.lyrico.ui.components.song.SongListItemActions
import com.lonx.lyrico.ui.components.song.SongListItemContent
import com.lonx.lyrico.ui.components.tabs.AppTabs
import com.lonx.lyrico.ui.components.text.AppText
import com.lonx.lyrico.ui.components.text.AppTextTone
import com.lonx.lyrico.ui.screens.album.AlbumActionsViewModel
import com.lonx.lyrico.ui.screens.batch.SongBatchSelectionActions
import com.lonx.lyrico.ui.screens.library.SongSelectionViewModel
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.AlbumDetailDestination
import com.ramcosta.composedestinations.generated.destinations.EditMetadataDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf


@Composable
@Destination<RootGraph>(route = "artist_detail")
fun ArtistDetailScreen(
    navigator: DestinationsNavigator,
    artistId: Long
) {
    val viewModel: ArtistDetailViewModel = koinViewModel(
        parameters = { parametersOf(artistId) }
    )
    val selectionViewModel: SongSelectionViewModel = koinViewModel()
    val artist by viewModel.artist.collectAsStateWithLifecycle()
    val songs by viewModel.songs.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()

    var selectedAlbum by remember { mutableStateOf<AlbumEntity?>(null) }
    val albumActionsViewModel: AlbumActionsViewModel = koinViewModel()
    val albumActionsUiState by albumActionsViewModel.uiState.collectAsStateWithLifecycle()

    val artistName = artist?.name.orEmpty()
    val isSelectionMode by selectionViewModel.isSelectionMode.collectAsStateWithLifecycle()
    val selectedSongUris by selectionViewModel.selectedSongUris.collectAsStateWithLifecycle()
    val swipeAnchorUri by selectionViewModel.swipeAnchorUri.collectAsStateWithLifecycle()

    var showAlbumActionSheet by remember { mutableStateOf(false) }
    var showDeleteAlbumDialog by remember { mutableStateOf(false) }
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { 2 })
    var isFabMenuExpanded by remember { mutableStateOf(false) }

    var selectedSong by remember { mutableStateOf<SongEntity?>(null) }
    var showMenuSheet by remember { mutableStateOf(false) }
    var showDetailSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }

    // Resolve the same artist artwork used by the list and cover renderer.
    val artistPosterState by viewModel.artistPosterEmbedState.collectAsStateWithLifecycle()
    var showArtistPosterSheet by remember { mutableStateOf(false) }
    var showArtistPosterDestination by remember { mutableStateOf(false) }
    val removalViewModel: com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterEditViewModel = koinViewModel()
    val removalState by removalViewModel.state.collectAsStateWithLifecycle()
    val posterMenu by removalViewModel.menu.collectAsStateWithLifecycle()
    var previewPoster by remember { mutableStateOf<com.lonx.lyrico.domain.poster.ResolvedArtistPoster?>(null) }
    LaunchedEffect(showArtistPosterSheet, artistId, songs) {
        if (showArtistPosterSheet) removalViewModel.loadPoster(artistId,
            songs.map { CoverCandidate(uri = it.uri.toUri(), lastUpdate = it.fileLastModified) })
    }
    var pendingPosterRemoval by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingPosterExport by remember { mutableStateOf<Set<Long>>(emptySet()) }
    BackHandler(enabled = isSelectionMode) {
        if (isFabMenuExpanded) {
            isFabMenuExpanded = false
        } else {
            selectionViewModel.exitSelectionMode()
        }
    }

    val allSelected = songs.isNotEmpty() && selectedSongUris.containsAll(songs.map { it.uri })
    val selection = if (isSelectionMode) SelectionTopBarState(
        title = stringResource(R.string.selection_mode_selected_count, selectedSongUris.size),
        allSelected = allSelected,
        onClose = selectionViewModel::exitSelectionMode,
        onToggleAll = {
            if (allSelected) selectionViewModel.deselectAll() else selectionViewModel.selectAll(songs)
        }
    ) else null

    val layoutState = ArtistDetailLayoutState(
        artist = artist,
        artistName = artistName,
        songs = songs,
        albums = albums,
        isSelectionMode = isSelectionMode,
        selectedSongUris = selectedSongUris,
        swipeSelectionLabel = swipeSelectionLabel,
        swipeSelectionSecondaryLabel = swipeSelectionSecondaryLabel,
        selection = selection,
        pagerState = pagerState,
    )
    val actions = ArtistDetailActions(
        onBack = { navigator.popBackStack() },
        onTabSelected = { index -> scope.launch { pagerState.animateScrollToPage(index) } },
        onAvatarClick = { showArtistPosterSheet = true },
        onSongClick = { song ->
            selectionViewModel.exitSelectionMode()
            navigator.navigate(EditMetadataDestination(songFileUri = song.uri))
        },
        onToggleSelection = { song -> selectionViewModel.toggleSelection(song.uri) },
        onSwipeSelection = { song -> selectionViewModel.swipeSelect(song, songs) },
        onShowSongMenu = { song -> selectedSong = song; showMenuSheet = true },
        onAlbumClick = { album ->
            selectionViewModel.exitSelectionMode()
            navigator.navigate(AlbumDetailDestination(albumId = album.id))
        },
        onAlbumActionClick = { album -> selectedAlbum = album; showAlbumActionSheet = true },
        onSelectAll = { selectionViewModel.selectAll(songs) },
        onDeselectAll = { selectionViewModel.deselectAll() },
        onCloseSelection = { selectionViewModel.exitSelectionMode() },
    )
    val songActions: @Composable () -> Unit = {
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
                    onRename = { song, newFileName ->
                        selectionViewModel.renameSong(song, newFileName)
                    }
                )
    }
    Box(modifier = Modifier.fillMaxSize()) {
        if (LocalUiEngine.current == UiEngine.SALT) {
            ArtistDetailPageSalt(layoutState, actions, songActions)
        } else {
            ArtistDetailPageMiuix(layoutState, actions, songActions)
        }
        selectedAlbum?.let { album ->
            AlbumActionBottomSheet(
                show = showAlbumActionSheet,
                albumName = album.name,
                isCalculatingReplayGain = albumActionsUiState.isCalculatingAlbumReplayGain,
                onDismissRequest = { showAlbumActionSheet = false },
                onDismissFinished = {
                    if (!showAlbumActionSheet && !showDeleteAlbumDialog) {
                        selectedAlbum = null
                    }
                },
                onShare = {
                    showAlbumActionSheet = false
                    albumActionsViewModel.shareAlbum(context, album.id)
                },
                onDelete = {
                    showAlbumActionSheet = false
                    showDeleteAlbumDialog = true
                },
                onCalculateReplayGain = {
                    showAlbumActionSheet = false
                    albumActionsViewModel.calculateAlbumReplayGain(album.id)
                }
            )

            YesNoDialog(
                title = stringResource(R.string.dialog_delete_album_title),
                show = showDeleteAlbumDialog,
                summary = stringResource(
                    R.string.dialog_delete_album_content,
                    album.songCount,
                    album.name
                ),
                onConfirm = {
                    showDeleteAlbumDialog = false
                    albumActionsViewModel.deleteAlbum(album.id)
                    selectedAlbum = null
                },
                onDismissRequest = {
                    showDeleteAlbumDialog = false
                    selectedAlbum = null
                }
            )
        }
        SongBatchSelectionActions(
            navigator = navigator,
            songs = songs,
            show = isSelectionMode,
            expanded = isFabMenuExpanded,
            selectedSongUris = selectedSongUris,
            onExpandedChange = { isFabMenuExpanded = it },
            onSetSelectionUris = selectionViewModel::setSelectionUris,
            onBatchDelete = selectionViewModel::batchDelete,
            onBatchShare = selectionViewModel::batchShare
        )

        // Both local image destinations share the picker and write workflow.
        ArtistPosterActionsSheet(
            show = showArtistPosterSheet,
            canViewPoster = !posterMenu.loading && posterMenu.source?.artistName == artistName,
            posterLoading = posterMenu.loading,
            posterError = posterMenu.error,
            onViewPoster = { previewPoster = posterMenu.source; showArtistPosterSheet = false },
            onAddLocalPoster = {
                showArtistPosterSheet = false
                showArtistPosterDestination = true
            },
            onDismissRequest = { showArtistPosterSheet = false },
            enabled = !artistPosterState.isRunning && !removalState.isRunning,
            onRemoveFromSongs = {
                showArtistPosterSheet = false
                pendingPosterRemoval = setOf(artistId)
            },
            onExportEmbedded = {
                showArtistPosterSheet = false
                pendingPosterExport = setOf(artistId)
            }
        )
        previewPoster?.let { source ->
            ImageViewer(
                items = listOf(source.viewerItem()), title = { source.artistName }, actionsEnabled = !removalState.isRunning && !artistPosterState.isRunning,
                cropTitle = stringResource(R.string.label_crop_artist_image),
                onCrop = { _, bitmap -> removalViewModel.cropPoster(source, bitmap) },
                onDismiss = { previewPoster = null }
            )
        }
        com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterAddHost(
            viewModel = viewModel,
            show = showArtistPosterDestination,
            onDismissRequest = { showArtistPosterDestination = false },
            enabled = !removalState.isRunning
        )

        com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterRemovalHost(
            removalViewModel, pendingPosterRemoval, { pendingPosterRemoval = emptySet() }
        )
        com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterExportHost(
            removalViewModel, pendingPosterExport, { pendingPosterExport = emptySet() }
        )
    }
}
