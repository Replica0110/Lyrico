package com.lonx.lyrico.ui.screens.library

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.artwork.CoverCandidate
import com.lonx.lyrico.data.db.entity.ArtistEntity
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.library.SortOrder
import com.lonx.lyrico.domain.poster.ResolvedArtistPoster
import com.lonx.lyrico.ui.components.artist.ArtistListItemContent
import com.lonx.lyrico.ui.components.bar.AlphabetSideBar
import com.lonx.lyrico.ui.components.bar.rememberAlphabetSideBarScrollController
import com.lonx.lyrico.ui.components.crop.ImageCropperSheet
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.image.ImageViewer
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.LibraryScanStatus
import com.lonx.lyrico.ui.components.library.LocalLibraryBottomContentPadding
import com.lonx.lyrico.ui.components.library.SelectableLibraryItem
import com.lonx.lyrico.ui.components.library.illustration.ArtistPosterIllustration
import com.lonx.lyrico.ui.components.library.illustration.ArtistsIllustration
import com.lonx.lyrico.ui.components.library.illustration.LoadErrorIllustration
import com.lonx.lyrico.ui.components.library.libraryOverlayInsets
import com.lonx.lyrico.ui.components.library.libraryScrollbarOverlay
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.components.poster.viewerItem
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.components.scaffold.scaffoldTopHorizontalPadding
import com.lonx.lyrico.ui.components.sheet.ItemMenuAction
import com.lonx.lyrico.ui.components.sheet.ItemMenuBottomSheet
import com.lonx.lyrico.ui.components.song.SongListItemActions
import com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterAddHost
import com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterRemovalHost
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.generated.destinations.ArtistDetailDestination
import com.ramcosta.composedestinations.generated.destinations.LocalSearchDestination
import com.ramcosta.composedestinations.generated.destinations.SettingsDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import my.nanihadesuka.compose.InternalLazyVerticalGridScrollbar
import my.nanihadesuka.compose.ScrollbarSelectionMode
import my.nanihadesuka.compose.ScrollbarSettings
import org.koin.androidx.compose.koinViewModel

@Composable
fun ArtistsPage(
    navigator: DestinationsNavigator,
    modifier: Modifier = Modifier,
    selectionViewModel: com.lonx.lyrico.ui.screens.artist.ArtistSelectionViewModel = koinViewModel(),
    editor: com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterEditViewModel = koinViewModel()
) {
    val viewModel: ArtistLibraryViewModel = koinViewModel()
    val removalViewModel = editor
    val removalState by removalViewModel.state.collectAsStateWithLifecycle()
    var menuArtist by remember { mutableStateOf<ArtistEntity?>(null) }
    var showArtistMenu by remember { mutableStateOf(false) }
    var addPosterArtist by remember { mutableStateOf<ArtistEntity?>(null) }
    var showAddPoster by remember { mutableStateOf(false) }
    val posterMenu by editor.menu.collectAsStateWithLifecycle()
    var previewPoster by remember { mutableStateOf<ResolvedArtistPoster?>(null) }
    var cropTarget by remember { mutableStateOf<ResolvedArtistPoster?>(null) }
    var cropBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showCrop by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val messages = LocalTopMessages.current
    LaunchedEffect(cropTarget, showCrop) {
        val target = cropTarget
        if (showCrop && target != null) {
            cropBitmap = withContext(Dispatchers.IO) {
                BitmapFactory.decodeByteArray(target.bytes, 0, target.bytes.size)
            }
            if (cropBitmap == null) {
                showCrop = false
                messages.show(context.getString(R.string.artist_poster_read_error), MessageKind.Error)
            }
        }
    }
    val selecting by selectionViewModel.isSelectionMode.collectAsStateWithLifecycle()
    val selectedIds by selectionViewModel.selectedIds.collectAsStateWithLifecycle()
    val swipeAnchor by selectionViewModel.swipeAnchorId.collectAsStateWithLifecycle()
    val swipeLabel = stringResource(if (!selecting) R.string.swipe_selection_enter_selection
        else if (swipeAnchor == null) R.string.swipe_selection_range_start else R.string.swipe_selection_range_end)
    val swipeSecondaryLabel = if (!selecting) stringResource(R.string.swipe_selection_range_start) else null
    var pendingRemoval by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val page by viewModel.page.collectAsStateWithLifecycle()
    var artistGridColumns by remember {
        mutableIntStateOf(1)
    }
    val artists = page.items
    LaunchedEffect(artists) { selectionViewModel.retainVisible(artists) }
    val artistCoverCandidates by viewModel.artistCoverCandidates.collectAsStateWithLifecycle()
    fun coverCandidates(id: Long): List<CoverCandidate> = artistCoverCandidates[id].orEmpty().map {
        CoverCandidate(uri = it.uri.toUri(), lastUpdate = it.lastModified)
    }
    val sortInfo = page.sortInfo
    val gridState = rememberLazyGridState()
    val alphabetScrollController = rememberAlphabetSideBarScrollController(gridState)

    val sections = remember(sortInfo.order) {
        if (sortInfo.order == SortOrder.ASC) SECTIONS_ASC else SECTIONS_DESC
    }
    val sectionIndexMap = remember(artists, sortInfo, artistGridColumns) {
        val map = mutableMapOf<String, Int>()

        if (sortInfo.sortBy.supportsIndex) {
            artists.forEachIndexed { index, artist ->
                if (!map.containsKey(artist.groupKey)) {
                    val rowStartIndex = index - index % artistGridColumns
                    map[artist.groupKey] = rowStartIndex
                }
            }
        }

        map
    }
    val enableIndex = artists.isNotEmpty() && sortInfo.sortBy.supportsIndex
    val pageContent: @Composable (PaddingValues, LibraryPageContent) -> Unit = { paddingValues, appearance ->
        Box(modifier = Modifier.fillMaxSize()) {
            if (artists.isEmpty()) {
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
                            illustration = { ArtistsIllustration(it) },
                            title = stringResource(R.string.empty_artists_title),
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
                    contentPadding = PaddingValues(top = paddingValues.calculateTopPadding()),
                ) {
                    BoxWithConstraints {
                        val targetColumns = if (maxWidth >= 600.dp) 2 else 1

                        LaunchedEffect(targetColumns) {
                            artistGridColumns = targetColumns
                        }

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(artistGridColumns),
                            modifier = Modifier
                                .then(appearance.scrollModifier())
                                .fillMaxHeight(),
                            state = gridState,
                            overscrollEffect = appearance.overscrollEffect(),
                            contentPadding = scaffoldContentPadding(
                                paddingValues = paddingValues,
                                bottomExtra = LocalLibraryBottomContentPadding.current,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            items(
                                items = artists,
                                key = { it.id }
                            ) { artist ->
                                SelectableLibraryItem(
                                    itemKey = artist.id,
                                    onClick = { navigator.navigate(ArtistDetailDestination(artistId = artist.id)) },
                                    isSelectionMode = selecting,
                                    isSelected = artist.id.toString() in selectedIds,
                                    swipeSelectionLabel = swipeLabel,
                                    swipeSelectionSecondaryLabel = swipeSecondaryLabel,
                                    onToggleSelection = { selectionViewModel.toggle(artist.id) },
                                    onSwipeSelection = { selectionViewModel.swipeSelect(artist, artists) }
                                ) {
                                    ArtistListItemContent(
                                        artist = artist,
                                        coverCandidates = coverCandidates(artist.id),
                                        trailingContent = {
                                            SongListItemActions(
                                                isSelectionMode = selecting, isSelected = artist.id.toString() in selectedIds,
                                                onToggleSelection = { selectionViewModel.toggle(artist.id) },
                                                onShowMenu = {
                                                    menuArtist = artist
                                                    editor.loadPoster(artist.id, coverCandidates(artist.id))
                                                    showArtistMenu = true
                                                }
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                if (!enableIndex) {
                    InternalLazyVerticalGridScrollbar(
                        state = gridState,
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
    val allSelected = artists.isNotEmpty() && selectedIds.size == artists.size
    when (LocalUiEngine.current) {
        UiEngine.SALT -> ArtistsPageSalt(
            title = stringResource(R.string.artist_list_title),
            subtitle = stringResource(R.string.artist_count, artists.size),
            artists = artists,
            sortInfo = sortInfo,
            isSelectionMode = selecting,
            selectedCount = selectedIds.size,
            allSelected = allSelected,
            onSettings = { navigator.navigate(SettingsDestination()) },
            onSearch = { navigator.navigate(LocalSearchDestination) },
            onSortChange = viewModel::onSortChange,
            onToggleAll = { if (allSelected) selectionViewModel.deselectAll() else selectionViewModel.selectAll(artists) },
            onExitSelection = selectionViewModel::exitSelectionMode,
            content = pageContent,
        )

        UiEngine.MIUIX -> ArtistsPageMiuix(
            title = stringResource(R.string.artist_list_title),
            subtitle = stringResource(R.string.artist_count, artists.size),
            artists = artists,
            sortInfo = sortInfo,
            isSelectionMode = selecting,
            selectedCount = selectedIds.size,
            allSelected = allSelected,
            isContentScrolled = { gridState.canScrollBackward },
            onSettings = { navigator.navigate(SettingsDestination()) },
            onSearch = { navigator.navigate(LocalSearchDestination) },
            onSortChange = viewModel::onSortChange,
            onToggleAll = { if (allSelected) selectionViewModel.deselectAll() else selectionViewModel.selectAll(artists) },
            onExitSelection = selectionViewModel::exitSelectionMode,
            content = pageContent,
        )
    }

    ItemMenuBottomSheet(
        show = showArtistMenu, label = menuArtist?.name.orEmpty(), enableNestedScroll = false,
        onDismissRequest = { showArtistMenu = false },
        onDismissFinished = { if (!showArtistMenu) menuArtist = null }
    ) {
        val source = posterMenu.source
        when {
            posterMenu.loading -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                when (LocalUiEngine.current) {
                    UiEngine.SALT -> ArtistsPosterLoadingIndicatorSalt()
                    UiEngine.MIUIX -> ArtistsPosterLoadingIndicatorMiuix()
                }
            }
            posterMenu.error -> IllustratedEmptyState(
                illustration = { LoadErrorIllustration(it) },
                title = stringResource(R.string.artist_poster_read_error),
                compact = true,
                icon = LucideIcons.RefreshCw,
                actionText = stringResource(R.string.refresh),
                onAction = { menuArtist?.let { editor.loadPoster(it.id, coverCandidates(it.id)) } }
            )
            source == null -> IllustratedEmptyState(
                illustration = { ArtistPosterIllustration(it) },
                title = stringResource(R.string.artist_poster_missing_title),
                compact = true,
                summary = stringResource(R.string.artist_poster_missing_summary),
                icon = LucideIcons.Image,
                actionText = stringResource(R.string.label_select_artist_image),
                onAction = {
                    if (!removalState.isRunning) {
                        addPosterArtist = menuArtist
                        showAddPoster = true
                        showArtistMenu = false
                    }
                },
            )
            else -> {
                ItemMenuAction(icon = LucideIcons.Image, tone = PreferenceIconTone.Appearance,
                    title = stringResource(R.string.poster_view_artwork), onClick = {
                    previewPoster = source
                    showArtistMenu = false
                })
                ItemMenuAction(
                    icon = LucideIcons.Crop, tone = PreferenceIconTone.Tools,
                    title = stringResource(R.string.label_crop_artist_image),
                    summary = if (!source.canCrop) stringResource(R.string.artist_poster_video_crop_unavailable) else null,
                    enabled = source.canCrop && !removalState.isRunning,
                    onClick = { cropTarget = source; showCrop = true; showArtistMenu = false }
                )
                ItemMenuAction(icon = LucideIcons.Trash, tone = PreferenceIconTone.Danger,
                    title = stringResource(R.string.poster_remove_artwork), enabled = !removalState.isRunning, onClick = {
                        menuArtist?.let { pendingRemoval = setOf(it.id) }
                        showArtistMenu = false
                    })
            }
        }
    }
    addPosterArtist?.let { artist ->
        key(artist.id) {
            val addViewModel: com.lonx.lyrico.ui.screens.artist.ArtistDetailViewModel = koinViewModel(
                key = "artist-poster-add-${artist.id}",
                parameters = { org.koin.core.parameter.parametersOf(artist.id) }
            )
            ArtistPosterAddHost(
                viewModel = addViewModel,
                show = showAddPoster,
                onDismissRequest = { showAddPoster = false },
                enabled = !removalState.isRunning
            )
        }
    }
    previewPoster?.let { source ->
        ImageViewer(
            items = listOf(source.viewerItem()), title = { source.artistName },
            onDismiss = { previewPoster = null },
            actionsEnabled = !removalState.isRunning,
            cropTitle = stringResource(R.string.label_crop_artist_image),
                onCrop = { _, bitmap -> editor.cropPoster(source, bitmap) }
        )
    }
    ImageCropperSheet(
        show = showCrop, bitmap = cropBitmap, title = stringResource(R.string.label_crop_artist_image),
        onCrop = { bitmap -> cropTarget?.let { editor.cropPoster(it, bitmap) }; showCrop = false },
        onDismissRequest = { showCrop = false },
        onDismissFinished = { if (!showCrop) { cropTarget = null; cropBitmap = null } }
    )
    ArtistPosterRemovalHost(removalViewModel, pendingRemoval, { pendingRemoval = emptySet() }, showProgress = false)
}
