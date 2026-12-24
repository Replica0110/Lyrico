package com.lonx.lyrico.ui.screens.search

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.domain.match.MusicMatchUtils
import com.lonx.lyrico.ui.components.bar.BindMiuixTopBarScrollState
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import com.lonx.lyrico.ui.components.bar.SearchBar
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.CoverIllustration
import com.lonx.lyrico.ui.components.library.illustration.LoadErrorIllustration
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
@Destination<RootGraph>(route = "search_cover")
fun SearchCoverScreen(
    keyword: String?,
    navigator: DestinationsNavigator,
    resultNavigator: ResultBackNavigator<String>
) {
    val viewModel: CoverSearchViewModel = koinViewModel()
    val uiState by viewModel.coverUiState.collectAsState()
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState { uiState.availableSources.size + 1 }
    val coverSearchState = rememberTextFieldState(initialText = keyword ?: uiState.searchKeyword)
    val salt = LocalUiEngine.current == UiEngine.SALT
    val imageSizeCache = remember { mutableStateOf<Map<String, Pair<Int, Int>>>(emptyMap()) }

    LaunchedEffect(keyword) { keyword?.let { viewModel.performCoverSearch(it) } }
    LaunchedEffect(uiState.selectedSource?.id, uiState.availableSources) {
        val selectedSource = uiState.selectedSource
        val targetPage = if (selectedSource == null) 0 else uiState.availableSources.indexOfFirst { it.id == selectedSource.id } + 1
        if (targetPage >= 0 && pagerState.currentPage != targetPage) pagerState.animateScrollToPage(targetPage)
    }
    LaunchedEffect(pagerState, uiState.availableSources.map { it.id }) {
        snapshotFlow { pagerState.currentPage }.collectLatest { page ->
            if (page == 0) viewModel.onAllSourcesSelected()
            else uiState.availableSources.getOrNull(page - 1)?.let { viewModel.onSourceSelected(it) }
        }
    }
    val localSegments = remember(uiState.searchKeyword) {
        MusicMatchUtils.splitToSegments(uiState.searchKeyword)
            .ifEmpty { listOf(uiState.searchKeyword.trim()) }.filter { it.isNotBlank() }
    }
    val submitSearch = {
        keyboardController?.hide()
        viewModel.onCoverKeywordChanged(coverSearchState.text.toString())
        viewModel.performCoverSearch()
    }

    val onCoverClick: (CoverSearchResult) -> Unit = { cover -> resultNavigator.navigateBack(cover.url) }
    val topAppBarScrollBehavior = rememberPageScrollBehavior()
    val searchField: @Composable (Modifier) -> Unit = { fieldModifier ->
        SearchBar(
            state = coverSearchState,
            placeholder = stringResource(R.string.search_cover_placeholder),
            onSearch = { submitSearch() },
            modifier = fieldModifier,
            actions = {
                Spacer(Modifier.width(8.dp))
                if (salt) SearchCoverActionsSalt(submitSearch)
                else SearchCoverActionsMiuix(submitSearch)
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
        SearchCoverContent(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            scrollBehavior = scrollBehavior,
            uiState = uiState,
            pagerState = pagerState,
            localSegments = localSegments,
            imageSizeCache = imageSizeCache,
            onSearch = viewModel::performCoverSearch,
            onLoadMore = viewModel::loadNextPage,
            loadingIndicator = if (salt) {
                { SearchCoverLoadingSalt(it) }
            } else {
                { SearchCoverLoadingMiuix(it) }
            },
            paginationFooter = if (salt) {
                { action -> SearchCoverPaginationFooterSalt(action) }
            } else {
                { action -> SearchCoverPaginationFooterMiuix(action) }
            },
            loadingMore = if (salt) {
                { SearchCoverLoadingMoreSalt() }
            } else {
                { SearchCoverLoadingMoreMiuix() }
            },
            onCoverClick = onCoverClick
        )
    }
    if (salt) SearchCoverSaltShell(
        title = stringResource(R.string.action_search_cover),
        onBack = { navigator.popBackStack() },
        searchField = searchField,
        sourceTabs = sourceTabs,
        content = { padding -> content(padding, topAppBarScrollBehavior) },
    ) else SearchCoverMiuixShell(
        title = stringResource(R.string.action_search_cover),
        onBack = { navigator.popBackStack() },
        scrollBehavior = topAppBarScrollBehavior,
        searchField = searchField,
        sourceTabs = sourceTabs,
        content = { padding -> content(padding, topAppBarScrollBehavior) },
    )
}

/** 结果区分页：来源、状态、排序和网格共用，主题只提供外壳、加载、底部分页与封面卡片。 */
@Composable
private fun SearchCoverContent(
    modifier: Modifier,
    contentPadding: PaddingValues,
    scrollBehavior: PageScrollBehavior,
    uiState: CoverSearchUiState,
    pagerState: PagerState,
    localSegments: List<String>,
    imageSizeCache: MutableState<Map<String, Pair<Int, Int>>>,
    onSearch: () -> Unit,
    onLoadMore: (String?) -> Unit,
    loadingIndicator: @Composable (Dp) -> Unit,
    paginationFooter: @Composable (SearchCoverPaginationAction) -> Unit,
    loadingMore: @Composable () -> Unit,
    onCoverClick: (CoverSearchResult) -> Unit
) {
    val stateModifier = Modifier.fillMaxSize().padding(contentPadding)

    Column(modifier = modifier) {
        if (uiState.isInitializing) {
            Box(stateModifier, Alignment.Center) { loadingIndicator(32.dp) }
            return@Column
        }
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            val source = if (page == 0) null else uiState.availableSources.getOrNull(page - 1)
            val results = if (page == 0) {
                uiState.coverResults.mapIndexed { index, cover ->
                    cover to MusicMatchUtils.calculateCoverMatchScore(localSegments, cover.title, cover.artist, index)
                }.sortedWith(
                    compareByDescending<Pair<CoverSearchResult, Double>> { it.second }
                        .thenByDescending { imageSizeCache.value[it.first.url]?.let { size -> size.first * size.second } ?: 0 }
                ).map { it.first }
            } else uiState.coverResults.filter { it.source == source }
            val sourceIds = if (source == null) uiState.availableSources.map { it.id } else listOf(source.id)
            val loadMoreError = sourceIds.firstNotNullOfOrNull { sourceId -> uiState.loadMoreErrors[sourceId]?.let { sourceId to it } }
            val isLoadingMore = sourceIds.any { it in uiState.loadingMoreSourceIds }
            val canLoadMore = sourceIds.any { uiState.hasMoreBySource[it] == true }
            val searchError = if (source == null) uiState.searchErrors.values.firstOrNull() else uiState.searchErrors[source.id]
            when {
                uiState.isSearching && (page == 0 || source == uiState.selectedSource) -> {
                    Box(stateModifier, Alignment.Center) { loadingIndicator(32.dp) }
                }
                searchError != null && results.isEmpty() -> IllustratedEmptyState(
                    illustration = { LoadErrorIllustration(it) },
                    title = stringResource(R.string.load_failed),
                    summary = searchError.asString(),
                    modifier = stateModifier,
                    actionText = stringResource(R.string.refresh),
                    icon = LucideIcons.RefreshCw,
                    onAction = onSearch,
                )
                results.isEmpty() -> IllustratedEmptyState(
                    illustration = { CoverIllustration(it) },
                    title = stringResource(R.string.search_no_results),
                    modifier = stateModifier,
                )
                else -> {
                    val gridState = rememberLazyGridState()
                    BindMiuixTopBarScrollState(scrollBehavior, active = page == pagerState.currentPage) { gridState.canScrollBackward }
                    val firstResultKey = results.firstOrNull()?.let { Triple(it.source.id, it.id, it.url) }
                    var previousFirstResultKey by remember(uiState.searchKeyword) { mutableStateOf(firstResultKey) }
                    val keepAtTop = previousFirstResultKey != firstResultKey && !gridState.canScrollBackward
                    SideEffect {
                        // Override key anchoring only while the reader is still at the beginning.
                        if (keepAtTop) gridState.requestScrollToItem(0)
                        previousFirstResultKey = firstResultKey
                    }
                    LaunchedEffect(uiState.searchKeyword) { gridState.scrollToItem(0) }
                    LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = 150.dp),
                    contentPadding = scaffoldContentPadding(contentPadding, topExtra = 12.dp, bottomExtra = 12.dp, horizontalExtra = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    overscrollEffect = if (LocalUiEngine.current == UiEngine.SALT) rememberOverscrollEffect() else null,
                    modifier = Modifier.fillMaxSize().pageScroll(scrollBehavior, active = page == pagerState.currentPage)
                ) {
                    items(results, key = { "${it.source.id}\u0000${it.id}\u0000${it.url}" }) { cover ->
                        CoverGridItem(
                            cover = cover,
                            onClick = { onCoverClick(cover) },
                            onImageSizeLoaded = { url, size -> imageSizeCache.value = imageSizeCache.value + (url to size) }
                        )
                    }
                    when {
                        isLoadingMore -> item(key = "cover_search_loading_more", span = { GridItemSpan(maxLineSpan) }) {
                            loadingMore()
                        }
                        loadMoreError != null -> item(key = "cover_search_load_more_error", span = { GridItemSpan(maxLineSpan) }) {
                            paginationFooter(SearchCoverPaginationAction.LoadMoreError { onLoadMore(loadMoreError.first) })
                        }
                        canLoadMore -> item(key = "cover_search_load_more", span = { GridItemSpan(maxLineSpan) }) {
                            paginationFooter(SearchCoverPaginationAction.LoadMore { onLoadMore(source?.id) })
                        }
                    }
                }
                }
            }
        }
    }
}

internal sealed interface SearchCoverPaginationAction {
    val onClick: () -> Unit
    class LoadMore(override val onClick: () -> Unit) : SearchCoverPaginationAction
    class LoadMoreError(override val onClick: () -> Unit) : SearchCoverPaginationAction
}

@Composable
fun CoverGridItem(
    cover: CoverSearchResult,
    onClick: () -> Unit,
    onImageSizeLoaded: (String, Pair<Int, Int>) -> Unit = { _, _ -> }
) {
    if (LocalUiEngine.current == UiEngine.SALT) CoverGridItemSalt(cover, onClick, onImageSizeLoaded)
    else CoverGridItemMiuix(cover, onClick, onImageSizeLoaded)
}
