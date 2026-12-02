package com.lonx.lyrico.ui.screens.album

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.entity.SongEntity
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.bar.SelectionTopBarState
import com.lonx.lyrico.ui.components.bar.SongSelectionTopAppBar
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.button.AppIconButton
import com.lonx.lyrico.ui.components.cover.CoverImage
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIcon
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.library.EmptyStateKind
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.SelectableLibraryItem
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.pageScroll
import com.lonx.lyrico.ui.components.scaffold.scaffoldTopHorizontalPadding
import com.lonx.lyrico.ui.components.song.SongActionSheets
import com.lonx.lyrico.ui.components.song.SongListItemActions
import com.lonx.lyrico.ui.components.song.SongListItemContent
import com.lonx.lyrico.ui.components.text.AppText
import com.lonx.lyrico.ui.components.text.AppTextTone
import com.lonx.lyrico.ui.screens.batch.SongBatchSelectionActions
import com.lonx.lyrico.ui.screens.library.SongSelectionViewModel
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.EditMetadataDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf


@Composable
@Destination<RootGraph>(route = "album_detail")
fun AlbumDetailScreen(
    navigator: DestinationsNavigator,
    albumId: Long
) {
    val viewModel: AlbumDetailViewModel = koinViewModel(
        parameters = { parametersOf(albumId) }
    )
    val selectionViewModel: SongSelectionViewModel = koinViewModel()
    val albumActionsViewModel: AlbumActionsViewModel = koinViewModel()
    val album by viewModel.album.collectAsStateWithLifecycle()
    val songs by viewModel.songs.collectAsStateWithLifecycle()
    val albumActionsUiState by albumActionsViewModel.uiState.collectAsStateWithLifecycle()
    val albumName = album?.name.orEmpty()
    val albumArtist = album?.albumArtist?.takeIf { it.isNotBlank() }
        ?: songs.firstNotNullOfOrNull { song ->
            song.albumArtist?.trim()?.takeIf { it.isNotBlank() }
        }
    val isSelectionMode by selectionViewModel.isSelectionMode.collectAsStateWithLifecycle()
    val selectedSongUris by selectionViewModel.selectedSongUris.collectAsStateWithLifecycle()
    val swipeAnchorUri by selectionViewModel.swipeAnchorUri.collectAsStateWithLifecycle()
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
    val listState = rememberLazyListState()
    val topAppBarScrollBehavior = rememberPageScrollBehavior { listState.canScrollBackward }
    val context = LocalContext.current
    var isFabMenuExpanded by remember { mutableStateOf(false) }

    var selectedSong by remember { mutableStateOf<SongEntity?>(null) }
    var showMenuSheet by remember { mutableStateOf(false) }
    var showDetailSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteAlbumDialog by remember { mutableStateOf(false) }

    LaunchedEffect(albumActionsViewModel, context) {
        albumActionsViewModel.events.collect { message ->
            message.asString(context)?.let { text ->
                Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
            }
        }
    }

    BackHandler(enabled = isSelectionMode) {
        if (isFabMenuExpanded) {
            isFabMenuExpanded = false
        } else {
            selectionViewModel.exitSelectionMode()
        }
    }

    val allSelected = songs.isNotEmpty() && songs.all { it.uri in selectedSongUris }
    val selectionState = if (isSelectionMode) {
        SelectionTopBarState(
            title = stringResource(R.string.selection_mode_selected_count, selectedSongUris.size),
            allSelected = allSelected,
            onClose = selectionViewModel::exitSelectionMode,
            onToggleAll = {
                if (allSelected) selectionViewModel.deselectAll()
                else selectionViewModel.selectAll(songs)
            }
        )
    } else {
        null
    }
    val presentationState = AlbumDetailPresentationState(
        title = albumName.ifBlank { stringResource(R.string.album_detail_title) },
        albumName = albumName,
        albumArtist = albumArtist,
        songs = songs,
        isSelectionMode = isSelectionMode,
        selectedSongUris = selectedSongUris,
        swipeSelectionLabel = swipeSelectionLabel,
        swipeSelectionSecondaryLabel = swipeSelectionSecondaryLabel,
        selection = selectionState,
        isCalculatingReplayGain = albumActionsUiState.isCalculatingAlbumReplayGain,
    )
    val actions = AlbumDetailActions(
        onBack = { navigator.popBackStack() },
        onShare = { albumActionsViewModel.shareAlbum(context, songs) },
        onDelete = { showDeleteAlbumDialog = true },
        onCalculateReplayGain = { albumActionsViewModel.calculateAlbumReplayGain(songs) },
        onOpenSong = { song -> navigator.navigate(EditMetadataDestination(songFileUri = song.uri)) },
        onToggleSelection = { song -> selectionViewModel.toggleSelection(song.uri) },
        onSwipeSelection = { song -> selectionViewModel.swipeSelect(song, songs) },
        onShowMenu = { song ->
            selectedSong = song
            showMenuSheet = true
        },
        onSelectAll = selectionViewModel::selectAll,
        onDeselectAll = selectionViewModel::deselectAll,
        onExitSelection = selectionViewModel::exitSelectionMode,
    )
    val pageContent: @Composable (PaddingValues, @Composable () -> Unit) -> Unit = { paddingValues, header ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldTopHorizontalPadding(paddingValues))
        ) {
            header()

            LazyColumn(
                modifier = Modifier
                    .pageScroll(topAppBarScrollBehavior)
                    .weight(1f),
                state = listState,
                contentPadding = PaddingValues(bottom = paddingValues.calculateBottomPadding() + 12.dp),
                overscrollEffect = if (LocalUiEngine.current == UiEngine.SALT) {
                    androidx.compose.foundation.rememberOverscrollEffect()
                } else {
                    null
                }
            ) {
                if (songs.isEmpty()) {
                    item("empty") {
                        IllustratedEmptyState(
                            kind = EmptyStateKind.Songs,
                            title = stringResource(R.string.empty_songs_title),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                items(
                    items = songs,
                    key = { song ->
                        song.uri.takeIf { it.isNotBlank() && it != "0" } ?: "song-${song.id}"
                    }
                ) { song ->
                    SelectableLibraryItem(
                        itemKey = song.uri,
                        isSelectionMode = isSelectionMode,
                        isSelected = selectedSongUris.contains(song.uri),
                        swipeSelectionLabel = swipeSelectionLabel,
                        swipeSelectionSecondaryLabel = swipeSelectionSecondaryLabel,
                        onClick = { actions.onOpenSong(song) },
                        onToggleSelection = { actions.onToggleSelection(song) },
                        onSwipeSelection = { actions.onSwipeSelection(song) }
                    ) {
                        SongListItemContent(
                            song = song,
                            showTrackNumbers = true,
                            trailingContent = {
                                Box(modifier = Modifier.padding(end = 8.dp)) {
                                    SongListItemActions(
                                        isSelectionMode = isSelectionMode,
                                        isSelected = selectedSongUris.contains(song.uri),
                                        onToggleSelection = { actions.onToggleSelection(song) },
                                        onShowMenu = { actions.onShowMenu(song) }
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (LocalUiEngine.current) {
            UiEngine.SALT -> AlbumDetailSalt(
                state = presentationState,
                actions = actions,
                content = pageContent,
            )

            UiEngine.MIUIX -> AlbumDetailMiuix(
                state = presentationState,
                actions = actions,
                scrollBehavior = topAppBarScrollBehavior,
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

        YesNoDialog(
            title = stringResource(R.string.dialog_delete_album_title),
            show = showDeleteAlbumDialog,
            summary = stringResource(
                R.string.dialog_delete_album_content,
                songs.size,
                albumName.ifBlank { stringResource(R.string.album_detail_title) }
            ),
            onConfirm = {
                showDeleteAlbumDialog = false
                albumActionsViewModel.deleteAlbum(songs)
                navigator.popBackStack()
            },
            onDismissRequest = { showDeleteAlbumDialog = false }
        )

        AlbumReplayGainProgressBottomSheet(
            uiState = albumActionsUiState,
            onDismissRequest = albumActionsViewModel::closeAlbumReplayGainProgressDialog,
            onDismissFinished = albumActionsViewModel::clearAlbumReplayGainProgressDialog,
            onAbort = albumActionsViewModel::cancelAlbumReplayGain
        )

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
    }
}

internal data class AlbumDetailPresentationState(
    val title: String,
    val albumName: String,
    val albumArtist: String?,
    val songs: List<SongEntity>,
    val isSelectionMode: Boolean,
    val selectedSongUris: Set<String>,
    val swipeSelectionLabel: String,
    val swipeSelectionSecondaryLabel: String?,
    val selection: SelectionTopBarState?,
    val isCalculatingReplayGain: Boolean,
)

internal data class AlbumDetailActions(
    val onBack: () -> Unit,
    val onShare: () -> Unit,
    val onDelete: () -> Unit,
    val onCalculateReplayGain: () -> Unit,
    val onOpenSong: (SongEntity) -> Unit,
    val onToggleSelection: (SongEntity) -> Unit,
    val onSwipeSelection: (SongEntity) -> Unit,
    val onShowMenu: (SongEntity) -> Unit,
    val onSelectAll: (List<SongEntity>) -> Unit,
    val onDeselectAll: () -> Unit,
    val onExitSelection: () -> Unit,
)
