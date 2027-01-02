package com.lonx.lyrico.ui.screens.library

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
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
import com.lonx.lyrico.ui.components.bar.PageScrollBar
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
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.components.poster.viewerItem
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.components.scaffold.scaffoldTopHorizontalPadding
import com.lonx.lyrico.ui.components.sheet.ItemMenuAction
import com.lonx.lyrico.ui.components.sheet.ItemMenuBottomSheet
import com.lonx.lyrico.ui.components.song.SongListItemActions
import com.lonx.lyrico.ui.navigation.AppNavigator
import com.lonx.lyrico.ui.navigation.ArtistDetailDestination
import com.lonx.lyrico.ui.navigation.LocalSearchDestination
import com.lonx.lyrico.ui.navigation.SettingsDestination
import com.lonx.lyrico.ui.screens.artist.ArtistDetailViewModel
import com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterAddHost
import com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterRemovalHost
import com.lonx.lyrico.ui.theme.LocalUiEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun ArtistsPage(
    navigator: AppNavigator,
    modifier: Modifier = Modifier,
    selectionViewModel: com.lonx.lyrico.ui.screens.artist.ArtistSelectionViewModel = koinViewModel(),
    editor: com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterEditViewModel = koinViewModel()
) {
    val viewModel: ArtistLibraryViewModel = koinViewModel()
    val removalViewModel = editor
    val removalState by removalViewModel.state.collectAsStateWithLifecycle()
    var menuArtist by remember { mutableStateOf<ArtistEntity?>(null) }
    var showArtistMenu by remember { mutableStateOf(false) }
    // 选图、授权或写入期间页面可能重建，按 ID 重新挂载同一个海报任务。
    var addPosterArtistId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showAddPoster by rememberSaveable { mutableStateOf(false) }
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
    val artists = page.items
    LaunchedEffect(artists) { selectionViewModel.retainVisible(artists) }
    val artistCoverCandidates by viewModel.artistCoverCandidates.collectAsStateWithLifecycle()
    fun coverCandidates(id: Long): List<CoverCandidate> = artistCoverCandidates[id].orEmpty().map {
        CoverCandidate(uri = it.uri.toUri(), lastUpdate = it.lastModified)
    }
    val sortInfo = page.sortInfo
    val gridState = rememberLibraryGridState(sortInfo, artists.size)
    val alphabetScrollController = rememberAlphabetSideBarScrollController(gridState)

    val sections = remember(sortInfo.order) {
        if (sortInfo.order == SortOrder.ASC) SECTIONS_ASC else SECTIONS_DESC
    }
    val enableIndex = artists.isNotEmpty() && sortInfo.sortBy.supportsIndex
    val pageContent: @Composable (PaddingValues, LibraryPageContent) -> Unit = { paddingValues, appearance ->
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val direction = LocalLayoutDirection.current
            val availableWidth = maxWidth - paddingValues.calculateStartPadding(direction) -
                paddingValues.calculateEndPadding(direction)
            val artistGridColumns = if (availableWidth >= 600.dp) 2 else 1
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
                val contentPadding = scaffoldContentPadding(
                    paddingValues = paddingValues,
                    topExtra = 8.dp,
                    bottomExtra = LocalLibraryBottomContentPadding.current + 8.dp,
                )
                appearance.Refresh(
                    isRefreshing = page.refreshing,
                    onRefresh = { viewModel.refreshSongs() },
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = contentPadding.calculateTopPadding()),
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(artistGridColumns),
                        modifier = Modifier
                            .then(appearance.scrollModifier())
                            .fillMaxHeight(),
                        state = gridState,
                        overscrollEffect = appearance.overscrollEffect(),
                        contentPadding = contentPadding,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(
                            items = artists,
                            key = { it.id }
                        ) { artist ->
                            val isSelected = artist.id.toString() in selectedIds
                            val candidates = remember(artist.id, artistCoverCandidates[artist.id]) {
                                coverCandidates(artist.id)
                            }
                            SelectableLibraryItem(
                                itemKey = artist.id,
                                onClick = { navigator.navigate(ArtistDetailDestination(artistId = artist.id)) },
                                isSelectionMode = selecting,
                                isSelected = isSelected,
                                swipeSelectionLabel = swipeLabel,
                                swipeSelectionSecondaryLabel = swipeSecondaryLabel,
                                onToggleSelection = { selectionViewModel.toggle(artist.id) },
                                onSwipeSelection = { selectionViewModel.swipeSelect(artist, artists) }
                            ) {
                                ArtistListItemContent(
                                    artist = artist,
                                    modifier = Modifier.padding(end = 8.dp),
                                    coverCandidates = candidates,
                                    trailingContent = {
                                        SongListItemActions(
                                            isSelectionMode = selecting,
                                            isSelected = isSelected,
                                            onToggleSelection = { selectionViewModel.toggle(artist.id) },
                                            onShowMenu = {
                                                menuArtist = artist
                                                editor.loadPoster(artist.id, candidates)
                                                showArtistMenu = true
                                            }
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
                if (!enableIndex) {
                    PageScrollBar(
                        state = gridState,
                        contentPadding = contentPadding,
                        modifier = Modifier.align(Alignment.CenterEnd),
                    )
                }
                if (enableIndex) {
                    AlphabetSideBar(
                        sections = sections,
                        sectionIndexMap = remember(artists, artistGridColumns) {
                            gridSectionStarts(artists, artistGridColumns) { it.groupKey }
                        },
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
            sortInfo = sortInfo,
            isSelectionMode = selecting,
            selectedCount = selectedIds.size,
            allSelected = allSelected,
            onSettings = { navigator.navigate(SettingsDestination) },
            onSearch = { navigator.navigate(LocalSearchDestination) },
            onSortByChange = viewModel::onSortByChange,
            onSortOrderChange = viewModel::onSortOrderChange,
            onToggleAll = { if (allSelected) selectionViewModel.deselectAll() else selectionViewModel.selectAll(artists) },
            onExitSelection = selectionViewModel::exitSelectionMode,
            content = pageContent,
        )

        UiEngine.MIUIX -> ArtistsPageMiuix(
            title = stringResource(R.string.artist_list_title),
            subtitle = stringResource(R.string.artist_count, artists.size),
            sortInfo = sortInfo,
            isSelectionMode = selecting,
            selectedCount = selectedIds.size,
            allSelected = allSelected,
            isContentScrolled = { gridState.canScrollBackward },
            onSettings = { navigator.navigate(SettingsDestination) },
            onSearch = { navigator.navigate(LocalSearchDestination) },
            onSortByChange = viewModel::onSortByChange,
            onSortOrderChange = viewModel::onSortOrderChange,
            onToggleAll = { if (allSelected) selectionViewModel.deselectAll() else selectionViewModel.selectAll(artists) },
            onExitSelection = selectionViewModel::exitSelectionMode,
            content = pageContent,
        )
    }

    val addViewModel = addPosterArtistId?.let { artistId ->
        koinViewModel<ArtistDetailViewModel>(
            key = "artist-poster-add-$artistId",
            parameters = { parametersOf(artistId) },
        )
    }
    // 同一列表只挂载一个写入面板。读图或等待授权时，不能用另一位艺术家替换它。
    val addState = addViewModel?.artistPosterEmbedState?.collectAsStateWithLifecycle()?.value
    val canAddPoster = !removalState.isRunning && addState?.hasContent != true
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
                actionText = if (canAddPoster) stringResource(R.string.label_select_artist_image) else null,
                onAction = {
                    if (canAddPoster) {
                        addPosterArtistId = menuArtist?.id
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
    if (addViewModel != null) {
        key(addPosterArtistId) {
            ArtistPosterAddHost(
                viewModel = addViewModel,
                artist = remember(artists, addPosterArtistId) { artists.firstOrNull { it.id == addPosterArtistId } },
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
