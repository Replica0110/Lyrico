package com.lonx.lyrico.ui.screens.search

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.metadata.MetadataFieldTarget
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.search.LyricsSearchResult
import com.lonx.lyrico.data.song.search.SongSearchResult
import com.lonx.lyrico.domain.match.MusicMatchUtils
import com.lonx.lyrico.ui.UiMessage
import com.lonx.lyrico.ui.components.bar.BindMiuixTopBarScrollState
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import com.lonx.lyrico.ui.components.bar.SearchBar
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.LoadErrorIllustration
import com.lonx.lyrico.ui.components.library.illustration.PluginsIllustration
import com.lonx.lyrico.ui.components.library.illustration.SearchIllustration
import com.lonx.lyrico.ui.components.lyrics.LyricsRenderConfigBottomSheet
import com.lonx.lyrico.ui.components.scaffold.pageScroll
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.components.tabs.SourcePillTab
import com.lonx.lyrico.ui.components.tabs.SourcePillTabRow
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.ramcosta.composedestinations.result.ResultBackNavigator
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@SuppressLint("LocalContextGetResourceValueCall")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Destination<RootGraph>(route = "search_results")
fun SearchResultsScreen(
    keyword: String?,
    navigator: DestinationsNavigator,
    resultNavigator: ResultBackNavigator<LyricsSearchResult>
) {
    val viewModel: SearchViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    val showLyricRenderConfigBottomSheet = remember { mutableStateOf(false) }
    val lyricConfig by viewModel.lyricConfigFlow.collectAsStateWithLifecycle()
    val keyboardController = LocalSoftwareKeyboardController.current
    var pendingApplySong by remember { mutableStateOf<SongSearchResult?>(null) }
    var showApplyBottomSheet by remember { mutableStateOf(false) }
    val songSearchState = rememberTextFieldState(initialText = keyword ?: uiState.searchKeyword)
    val pagerState = rememberPagerState { uiState.availableSources.size + 1 }
    val salt = LocalUiEngine.current == UiEngine.SALT

    LaunchedEffect(keyword) {
        keyword?.let { viewModel.performSearch(it) }
    }

    // 手势停稳后再切换来源；读取最新列表，避免初始化时捕获空来源。
    val currentSources by rememberUpdatedState(uiState.availableSources)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage to currentSources }
            .collectLatest { (page, sources) ->
                if (sources.isEmpty()) return@collectLatest
                if (page == 0) {
                    viewModel.onAllSourcesSelected()
                } else {
                    sources.getOrNull(page - 1)?.let { viewModel.onSearchSourceSelected(it) }
                }
            }
    }

    val submitSearch = {
        keyboardController?.hide()
        viewModel.onKeywordChanged(songSearchState.text.toString())
        viewModel.performSearch()
    }
    val selectedSourceSupportsLyrics = if (pagerState.currentPage == 0) {
        uiState.availableSources.any { it.supportsLyrics }
    } else {
        uiState.availableSources.getOrNull(pagerState.currentPage - 1)?.supportsLyrics == true
    }
    val onSongClick: (SongSearchResult) -> Unit = { song ->
        pendingApplySong = song
        showApplyBottomSheet = true
    }

    val topAppBarScrollBehavior = rememberPageScrollBehavior()
    val searchField: @Composable (Modifier) -> Unit = { fieldModifier ->
        SearchBar(
            state = songSearchState,
            placeholder = stringResource(R.string.search_main_placeholder),
            onSearch = { submitSearch() },
            modifier = fieldModifier,
            actions = {
                Spacer(Modifier.width(8.dp))
                if (salt) SearchResultsActionsSalt(submitSearch)
                else SearchResultsActionsMiuix(submitSearch)
            },
        )
    }
    val sourceTabs: @Composable () -> Unit = {
        if (!uiState.isInitializing && uiState.availableSources.isNotEmpty()) {
            SourcePillTabRow(
                tabs = listOf(SourcePillTab(stringResource(R.string.search_type_all), imageVector = LucideIcons.Search)) +
                    uiState.availableSources.map { source ->
                        SourcePillTab(source.labelRes?.let { stringResource(it) } ?: source.name, iconPath = source.iconPath)
                    },
                selectedTabIndex = pagerState.targetPage,
                tabStyle = uiState.searchSourceTabStyle,
                onTabSelected = { index -> scope.launch { pagerState.animateScrollToPage(index) } },
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
    }
    val content: @Composable (PaddingValues, PageScrollBehavior) -> Unit = { contentPadding, scrollBehavior ->
        SearchResultsContent(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            scrollBehavior = scrollBehavior,
            uiState = uiState,
            pagerState = pagerState,
            onRefresh = viewModel::performSearch,
            onLoadMore = viewModel::loadNextPage,
            loadingIndicator = if (salt) {
                { SearchResultsLoadingSalt(32.dp) }
            } else {
                { SearchResultsLoadingMiuix(32.dp) }
            },
            paginationFooter = if (salt) {
                { action -> SearchResultsPaginationFooterSalt(action) }
            } else {
                { action -> SearchResultsPaginationFooterMiuix(action) }
            },
            onSongClick = onSongClick
        )
    }

    if (salt) SearchResultsSaltShell(
        title = stringResource(R.string.action_search),
        onBack = { navigator.popBackStack() },
        onOpenLyricsSettings = if (selectedSourceSupportsLyrics) { { showLyricRenderConfigBottomSheet.value = true } } else null,
        searchField = searchField,
        sourceTabs = sourceTabs,
        content = { padding -> content(padding, topAppBarScrollBehavior) },
    ) else SearchResultsMiuixShell(
        title = stringResource(R.string.action_search),
        onBack = { navigator.popBackStack() },
        scrollBehavior = topAppBarScrollBehavior,
        onOpenLyricsSettings = if (selectedSourceSupportsLyrics) { { showLyricRenderConfigBottomSheet.value = true } } else null,
        searchField = searchField,
        sourceTabs = sourceTabs,
        content = { padding -> content(padding, topAppBarScrollBehavior) },
    )

    val uncheckedResultFields by viewModel.uncheckedResultFields.collectAsStateWithLifecycle()
    val visibleResultTargets by viewModel.visibleResultTargets.collectAsStateWithLifecycle()
    SearchResultApplyBottomSheet(
        visibleTargets = visibleResultTargets.orEmpty(),
        uncheckedTargets = uncheckedResultFields,
        onSelectionChange = viewModel::setResultFieldSelection,
        show = showApplyBottomSheet && visibleResultTargets != null,
        song = pendingApplySong,
        supportsLyrics = uiState.availableSources.firstOrNull {
            it.id == pendingApplySong?.pluginId
        }?.supportsLyrics == true && visibleResultTargets?.contains(MetadataFieldTarget.LYRICS) == true,
        lyricsState = uiState.lyricsState,
        showAllFields = uiState.showAllSearchResultFields,
        onLoadLyrics = viewModel::loadLyrics,
        onOpenLyricsConfig = { showLyricRenderConfigBottomSheet.value = true },
        onDismissRequest = { showApplyBottomSheet = false },
        onDismissFinished = {
            pendingApplySong = null
            viewModel.clearLyrics()
        },
        onApply = { songToApply, lyrics, targets ->
            showApplyBottomSheet = false
            resultNavigator.navigateBack(
                LyricsSearchResult(
                    title = songToApply.title,
                    artist = songToApply.artist,
                    album = songToApply.album,
                    lyrics = lyrics,
                    date = songToApply.date,
                    trackerNumber = songToApply.trackNumber,
                    picUrl = songToApply.picUrl,
                    pluginId = songToApply.pluginId,
                    pluginName = songToApply.pluginName,
                    applyTargets = targets,
                    fields = songToApply.fields
                )
            )
        }
    )

    LyricsRenderConfigBottomSheet(
        show = showLyricRenderConfigBottomSheet.value,
        config = lyricConfig,
        onDismissRequest = { showLyricRenderConfigBottomSheet.value = false },
        onLyricFormatChange = viewModel::setLyricFormat,
        onRomaEnabledChange = viewModel::setRomaEnabled,
        onLineOrderChange = viewModel::setLyricLineOrder,
        onTranslationEnabledChange = viewModel::setTranslationEnabled,
        onOnlyTranslationIfAvailableChange = viewModel::setOnlyTranslationIfAvailable,
        onRemoveEmptyLinesChange = viewModel::setRemoveEmptyLines,
        onConversionModeChange = viewModel::setConversionMode
    )
}

/** 两引擎共享来源分页、结果状态与排序，主题只提供加载、底部分页和条目排版。 */
@Composable
internal fun SearchResultsContent(
    modifier: Modifier,
    contentPadding: PaddingValues,
    scrollBehavior: PageScrollBehavior,
    uiState: SearchUiState,
    pagerState: PagerState,
    onRefresh: () -> Unit,
    onLoadMore: (String?) -> Unit,
    loadingIndicator: @Composable () -> Unit,
    paginationFooter: @Composable (SearchPaginationAction) -> Unit,
    onSongClick: (SongSearchResult) -> Unit
) {
    val stateModifier = Modifier.fillMaxSize().padding(contentPadding)

    Column(modifier = modifier) {
        if (uiState.isInitializing) {
            Box(stateModifier, Alignment.Center) { loadingIndicator() }
            return@Column
        }
        if (uiState.availableSources.isEmpty()) {
            IllustratedEmptyState(
                illustration = { PluginsIllustration(it) },
                title = stringResource(R.string.plugin_empty),
                modifier = stateModifier,
            )
            return@Column
        }

        val allSourceResults = rememberOptimizedAllSourceResults(
            keyword = uiState.searchKeyword,
            sources = uiState.availableSources,
            searchResultPages = uiState.searchResultPages
        )
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            val source = if (page == 0) null else uiState.availableSources.getOrNull(page - 1)
            val results = if (page == 0) allSourceResults else uiState.searchResults[source?.id].orEmpty()
            val pageSourceIds = if (page == 0) uiState.availableSources.map { it.id } else listOfNotNull(source?.id)
            val loadMoreError = pageSourceIds.firstNotNullOfOrNull { sourceId ->
                uiState.loadMoreErrors[sourceId]?.let { sourceId to it }
            }
            val isLoadingMore = pageSourceIds.any { it in uiState.loadingMoreSourceIds }
            val canLoadMore = pageSourceIds.any { uiState.hasMoreBySource[it] == true }
            val isPageSearching = pageSourceIds.any { it in uiState.searchingSourceIds } ||
                (uiState.isSearching && uiState.searchingSourceIds.isEmpty())
            val searchError = if (page == 0) uiState.searchErrors.values.firstOrNull() else source?.let { uiState.searchErrors[it.id] }
            when {
                isPageSearching && results.isEmpty() -> Box(stateModifier, Alignment.Center) {
                    loadingIndicator()
                }
                searchError != null && results.isEmpty() -> IllustratedEmptyState(
                    illustration = { LoadErrorIllustration(it) },
                    title = stringResource(R.string.load_failed),
                    summary = searchError.asString(),
                    modifier = stateModifier,
                    actionText = stringResource(R.string.refresh),
                    icon = LucideIcons.RefreshCw,
                    onAction = onRefresh,
                )
                results.isEmpty() -> IllustratedEmptyState(
                    illustration = { SearchIllustration(it) },
                    title = stringResource(R.string.search_no_results),
                    modifier = stateModifier,
                )
                else -> PaginatedSearchResultList(
                    contentPadding = contentPadding,
                    scrollBehavior = scrollBehavior,
                    active = page == pagerState.currentPage,
                    results = results,
                    searchKeyword = uiState.searchKeyword,
                    canLoadMore = canLoadMore,
                    isLoadingMore = isLoadingMore,
                    loadMoreError = loadMoreError?.second,
                    onLoadMore = { onLoadMore(loadMoreError?.first ?: source?.id) },
                    loadingIndicator = loadingIndicator,
                    paginationFooter = paginationFooter,
                    onSongClick = onSongClick
                )
            }
        }
    }
}

@Composable
private fun PaginatedSearchResultList(
    contentPadding: PaddingValues,
    scrollBehavior: PageScrollBehavior,
    active: Boolean,
    results: List<SongSearchResult>,
    searchKeyword: String,
    canLoadMore: Boolean,
    isLoadingMore: Boolean,
    loadMoreError: UiMessage?,
    onLoadMore: () -> Unit,
    loadingIndicator: @Composable () -> Unit,
    paginationFooter: @Composable (SearchPaginationAction) -> Unit,
    onSongClick: (SongSearchResult) -> Unit
) {
    val listState = rememberLazyListState()
    BindMiuixTopBarScrollState(scrollBehavior, active) { listState.canScrollBackward }
    val firstResultKey = results.firstOrNull()?.let { it.pluginId to it.id }
    var previousFirstResultKey by remember(searchKeyword) { mutableStateOf(firstResultKey) }
    val keepAtTop = previousFirstResultKey != firstResultKey && !listState.canScrollBackward
    SideEffect {
        // Override key anchoring only while the reader is still at the beginning.
        if (keepAtTop) listState.requestScrollToItem(0)
        previousFirstResultKey = firstResultKey
    }
    LaunchedEffect(searchKeyword) { listState.scrollToItem(0) }
    LazyColumn(
        state = listState,
        overscrollEffect = if (LocalUiEngine.current == UiEngine.SALT) rememberOverscrollEffect() else null,
        contentPadding = scaffoldContentPadding(contentPadding, bottomExtra = 12.dp, horizontalExtra = 12.dp),
        modifier = Modifier.fillMaxSize().pageScroll(scrollBehavior, active)
    ) {
        items(results, key = { "${it.pluginId.length}:${it.pluginId}${it.id}" }) { song ->
            SearchResultItem(song = song, onClick = { onSongClick(song) })
        }
        when {
            isLoadingMore -> item(key = "search_loading_more") { loadingIndicator() }
            loadMoreError != null -> item(key = "search_load_more_error") {
                paginationFooter(SearchPaginationAction.LoadMoreError(onLoadMore))
            }
            canLoadMore -> item(key = "search_load_more") {
                paginationFooter(SearchPaginationAction.LoadMore(onLoadMore))
            }
        }
    }
}

internal sealed interface SearchPaginationAction {
    val onClick: () -> Unit
    class LoadMore(override val onClick: () -> Unit) : SearchPaginationAction
    class LoadMoreError(override val onClick: () -> Unit) : SearchPaginationAction
}

@Composable
fun SearchResultItem(
    song: SongSearchResult,
    showCover: Boolean = true,
    showExtendedMetadata: Boolean = true,
    onClick: () -> Unit
) {
    if (LocalUiEngine.current == UiEngine.SALT) {
        SearchResultItemSalt(song, showCover, showExtendedMetadata, onClick)
    } else {
        SearchResultItemMiuix(song, showCover, showExtendedMetadata, onClick)
    }
}

private fun formatSearchResultDuration(durationMs: Long): String {
    if (durationMs <= 0L) return ""
    val totalSeconds = durationMs / 1000
    val seconds = totalSeconds % 60
    val totalMinutes = totalSeconds / 60
    val minutes = totalMinutes % 60
    val hours = totalMinutes / 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds)
    else "%d:%02d".format(totalMinutes, seconds)
}

@Composable
internal fun rememberOptimizedAllSourceResults(
    keyword: String,
    sources: List<SearchSourceUiModel>,
    searchResultPages: Map<String, List<List<SongSearchResult>>>
): List<SongSearchResult> {
    val sourceIds = sources.map { it.id }
    val pageCount = sourceIds.maxOfOrNull { searchResultPages[it].orEmpty().size } ?: 0
    return buildList {
        for (pageIndex in 0 until pageCount) {
            val sourcePageResults = sourceIds.map { sourceId -> searchResultPages[sourceId]?.getOrNull(pageIndex).orEmpty() }
            val optimizedPage = key(pageIndex) {
                remember(keyword, sourceIds, sourcePageResults) {
                    optimizedAllSourcePage(keyword, sourcePageResults)
                }
            }
            addAll(optimizedPage)
        }
    }
}

private fun optimizedAllSourcePage(
    keyword: String,
    sourcePageResults: List<List<SongSearchResult>>
): List<SongSearchResult> {
    val localSegments = MusicMatchUtils.splitToSegments(keyword)
    return sourcePageResults.flatMap { results ->
        results.mapIndexed { index, result ->
            result to MusicMatchUtils.calculateCoverMatchScore(localSegments, result.title, result.artist, index)
        }.sortedByDescending { (_, score) -> score }.take(ALL_SOURCE_RESULT_LIMIT)
    }.sortedByDescending { (_, score) -> score }.map { (result, _) -> result }
}

@Composable
internal fun searchResultDisplay(
    song: SongSearchResult,
    showCover: Boolean,
    showExtendedMetadata: Boolean,
    imageSize: Pair<Int, Int>?
): SearchResultDisplay {
    val fields = song.normalizedFields()
    val discNumber = fields["disc_number"].orEmpty()
    val trackInfo = when {
        song.trackNumber.isNotBlank() && discNumber.isNotBlank() -> stringResource(
            R.string.search_result_track_of_disc, song.trackNumber, discNumber
        )
        song.trackNumber.isNotBlank() -> stringResource(R.string.label_track_number) + ": " + song.trackNumber
        discNumber.isNotBlank() -> stringResource(R.string.label_disc_number) + ": " + discNumber
        else -> ""
    }
    val artistAlbum = buildList {
        if (song.artist.isNotBlank()) add(song.artist)
        if (song.album.isNotBlank()) add(song.album)
    }.joinToString(" • ")
    return SearchResultDisplay(
        title = song.title,
        pluginName = song.pluginName.ifBlank { song.pluginId },
        artistAlbum = artistAlbum,
        trackInfo = trackInfo,
        extraInfo = buildList {
            if (song.date.isNotBlank()) add(song.date)
            if (showExtendedMetadata && trackInfo.isNotBlank()) add(trackInfo)
        }.joinToString(" • "),
        lyricist = if (showExtendedMetadata) fields["lyricist"].orEmpty() else "",
        composer = if (showExtendedMetadata) fields["composer"].orEmpty() else "",
        comment = if (showExtendedMetadata) fields["comment"].orEmpty() else "",
        duration = if (showExtendedMetadata) formatSearchResultDuration(song.duration) else "",
        imageSize = imageSize,
        showCover = showCover,
        showExtendedMetadata = showExtendedMetadata
    )
}

internal data class SearchResultDisplay(
    val title: String,
    val pluginName: String,
    val artistAlbum: String,
    val trackInfo: String,
    val extraInfo: String,
    val lyricist: String,
    val composer: String,
    val comment: String,
    val duration: String,
    val imageSize: Pair<Int, Int>?,
    val showCover: Boolean,
    val showExtendedMetadata: Boolean
)

private const val ALL_SOURCE_RESULT_LIMIT = 3
