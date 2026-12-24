package com.lonx.lyrico.ui.screens.library

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.lonx.lyrico.data.db.entity.AlbumEntity
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.library.SortOrder
import com.lonx.lyrico.ui.components.bar.AlphabetSideBar
import com.lonx.lyrico.ui.components.bar.rememberAlphabetSideBarScrollController
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.library.AlbumActionBottomSheet
import com.lonx.lyrico.ui.components.library.AlbumGridItem
import com.lonx.lyrico.ui.components.library.illustration.AlbumsIllustration
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.LibraryScanStatus
import com.lonx.lyrico.ui.components.library.LocalLibraryBottomContentPadding
import com.lonx.lyrico.ui.components.library.libraryOverlayInsets
import com.lonx.lyrico.ui.components.library.libraryScrollbarOverlay
import com.lonx.lyrico.ui.components.library.rememberAlbumGridTextStyle
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.components.scaffold.scaffoldTopHorizontalPadding
import com.lonx.lyrico.ui.screens.album.AlbumActionsViewModel
import com.lonx.lyrico.ui.screens.album.AlbumReplayGainProgressBottomSheet
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.generated.destinations.AlbumDetailDestination
import com.ramcosta.composedestinations.generated.destinations.LocalSearchDestination
import com.ramcosta.composedestinations.generated.destinations.SettingsDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import my.nanihadesuka.compose.InternalLazyVerticalGridScrollbar
import my.nanihadesuka.compose.ScrollbarSelectionMode
import my.nanihadesuka.compose.ScrollbarSettings
import org.koin.androidx.compose.koinViewModel

@Composable
fun AlbumsPage(
    navigator: DestinationsNavigator,
    modifier: Modifier = Modifier
) {
    val viewModel: AlbumLibraryViewModel = koinViewModel()
    val albumActionsViewModel: AlbumActionsViewModel = koinViewModel()
    val page by viewModel.page.collectAsStateWithLifecycle()
    val albumActionsUiState by albumActionsViewModel.uiState.collectAsStateWithLifecycle()

    val albums = page.items
    val sortInfo = page.sortInfo
    val albumGridColumns by viewModel.gridColumns.collectAsStateWithLifecycle()
    val albumTextStyle = rememberAlbumGridTextStyle(albumGridColumns)
    val gridState = rememberLazyGridState()
    val alphabetScrollController = rememberAlphabetSideBarScrollController(gridState)
    val context = LocalContext.current
    var selectedAlbum by remember { mutableStateOf<AlbumEntity?>(null) }
    var showAlbumActionSheet by remember { mutableStateOf(false) }
    var showDeleteAlbumDialog by remember { mutableStateOf(false) }

    LaunchedEffect(albumActionsViewModel, context) {
        albumActionsViewModel.events.collect { message ->
            message.asString(context)?.let { text ->
                Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val sections = remember(sortInfo.order) {
        if (sortInfo.order == SortOrder.ASC) SECTIONS_ASC else SECTIONS_DESC
    }
    val sectionIndexMap = remember(albums, sortInfo, albumGridColumns) {
        val map = mutableMapOf<String, Int>()
        val columns = albumGridColumns.coerceAtLeast(1)

        if (sortInfo.sortBy.supportsIndex) {
            albums.forEachIndexed { index, album ->
                if (!map.containsKey(album.groupKey)) {
                    val rowStartIndex = index - index % columns
                    map[album.groupKey] = rowStartIndex
                }
            }
        }
        map
    }
    val enableIndex = albums.isNotEmpty() && sortInfo.sortBy.supportsIndex
    val pageContent: @Composable (PaddingValues, LibraryPageContent) -> Unit = { paddingValues, appearance ->
        Box(modifier = Modifier.fillMaxSize()) {
            if (albums.isEmpty()) {
                Box(
                    modifier = Modifier
                        .padding(scaffoldTopHorizontalPadding(paddingValues))
                        .fillMaxSize()
                ) {
                    if (page.refreshing) {
                        val scan by viewModel.scanState.collectAsStateWithLifecycle()
                        LibraryScanStatus(progress = scan.displayProgress)
                    } else {
                        IllustratedEmptyState(
                            illustration = { AlbumsIllustration(it) },
                            title = stringResource(R.string.empty_albums_title),
                            modifier = Modifier.align(Alignment.Center),
                            icon = LucideIcons.RefreshCw,
                            actionText = stringResource(R.string.refresh),
                            onAction = { viewModel.refreshSongs() },
                        )
                    }
                }
            } else {
                appearance.Refresh(
                    isRefreshing = page.refreshing,
                    onRefresh = { viewModel.refreshSongs() },
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = paddingValues.calculateTopPadding() + 12.dp,
                    ),
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(albumGridColumns),
                        state = gridState,
                        modifier = Modifier
                            .then(appearance.scrollModifier())
                            .fillMaxSize(),
                        contentPadding = scaffoldContentPadding(
                            paddingValues = paddingValues,
                            topExtra = 12.dp,
                            bottomExtra = 12.dp + LocalLibraryBottomContentPadding.current,
                            horizontalExtra = 12.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        overscrollEffect = appearance.overscrollEffect()
                    ) {
                        items(
                            items = albums,
                            key = { it.id }
                        ) { album ->
                            AlbumGridItem(
                                albumName = album.name,
                                summary = buildAlbumSummary(
                                    songCountText = stringResource(
                                        R.string.song_count,
                                        album.songCount
                                    ),
                                    year = album.year
                                ),
                                coverUri = album.coverSongUri,
                                coverLastModified = album.coverSongLastModified,
                                titleStyle = albumTextStyle.title,
                                summaryStyle = albumTextStyle.summary,
                                titleMaxLines = albumTextStyle.titleMaxLines,
                                onClick = {
                                    navigator.navigate(AlbumDetailDestination(albumId = album.id))
                                },
                                onLongClick = {
                                    selectedAlbum = album
                                    showAlbumActionSheet = true
                                }
                            )
                        }
                    }
                }
                if (!enableIndex) {
                    InternalLazyVerticalGridScrollbar(
                        state = gridState,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .libraryScrollbarOverlay(
                                paddingValues = paddingValues,
                                extraTop = 12.dp,
                                extraBottom = 12.dp,
                            ),
                        settings = ScrollbarSettings.Default.copy(
                            alwaysShowScrollbar = true,
                            selectionMode = ScrollbarSelectionMode.Full,
                            thumbUnselectedColor = appearance.scrollbarColor(),
                            thumbSelectedColor = appearance.scrollbarColor(),
                        ),
                    )
                }
                if (enableIndex) {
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
    }
    when (LocalUiEngine.current) {
        UiEngine.SALT -> AlbumsPageSalt(
            title = stringResource(R.string.album_list_title),
            subtitle = stringResource(R.string.album_count, albums.size),
            albumGridColumns = albumGridColumns,
            sortInfo = sortInfo,
            onSettings = { navigator.navigate(SettingsDestination()) },
            onSearch = { navigator.navigate(LocalSearchDestination) },
            onGridColumnsChange = viewModel::setGridColumns,
            onSortChange = viewModel::onSortChange,
            content = pageContent,
        )

        UiEngine.MIUIX -> AlbumsPageMiuix(
            title = stringResource(R.string.album_list_title),
            subtitle = stringResource(R.string.album_count, albums.size),
            albumGridColumns = albumGridColumns,
            sortInfo = sortInfo,
            isContentScrolled = { gridState.canScrollBackward },
            onSettings = { navigator.navigate(SettingsDestination()) },
            onSearch = { navigator.navigate(LocalSearchDestination) },
            onGridColumnsChange = viewModel::setGridColumns,
            onSortChange = viewModel::onSortChange,
            modifier = modifier,
            content = pageContent,
        )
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

    AlbumReplayGainProgressBottomSheet(
        uiState = albumActionsUiState,
        onDismissRequest = albumActionsViewModel::closeAlbumReplayGainProgressDialog,
        onDismissFinished = albumActionsViewModel::clearAlbumReplayGainProgressDialog,
        onAbort = albumActionsViewModel::cancelAlbumReplayGain
    )
}

private fun buildAlbumSummary(
    songCountText: String,
    year: String?
): String {
    return listOfNotNull(
        songCountText,
        year?.takeIf { it.isNotBlank() }
    ).joinToString(" ")
}
