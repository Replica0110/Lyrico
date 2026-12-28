package com.lonx.lyrico.ui.screens.search

import android.annotation.SuppressLint
import android.content.ClipData
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.metadata.MetadataFieldTarget
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.search.LyricsSearchResult
import com.lonx.lyrico.ui.UiMessage
import com.lonx.lyrico.ui.components.bar.BindMiuixTopBarScrollState
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import com.lonx.lyrico.ui.components.bar.SearchBar
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.button.PillButtonSize
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.LoadErrorIllustration
import com.lonx.lyrico.ui.components.library.illustration.LyricsIllustration
import com.lonx.lyrico.ui.components.library.illustration.PluginsIllustration
import com.lonx.lyrico.ui.components.lyrics.LyricsPreviewPane
import com.lonx.lyrico.ui.components.lyrics.LyricsRenderConfigBottomSheet
import com.lonx.lyrico.ui.components.scaffold.pageScroll
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.components.sheet.ActionBottomSheet
import com.lonx.lyrico.ui.components.sheet.SheetActionBar
import com.lonx.lyrico.ui.components.tabs.SourcePillTab
import com.lonx.lyrico.ui.components.tabs.SourcePillTabRow
import com.lonx.lyrico.ui.navigation.AppNavigator
import com.lonx.lyrico.ui.playback.LocalPlayMusic
import com.lonx.lyrico.ui.playback.LyricsAudition
import com.lonx.lyrico.ui.theme.LocalUiEngine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@SuppressLint("LocalContextGetResourceValueCall")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SearchLyricsScreen(
    title: String,
    artist: String,
    album: String,
    date: String,
    songLanguage: String? = null,
    navigator: AppNavigator,
) {
    val viewModel: LyricsSearchViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val lyricConfig by viewModel.lyricConfigFlow.collectAsStateWithLifecycle()
    val initialKeyword = remember(title, artist) {
        listOf(title, artist).filter { it.isNotBlank() }.joinToString(" ")
    }
    val searchFieldState = rememberTextFieldState(initialText = initialKeyword)
    val pagerState = rememberPagerState { uiState.availableSources.size + 1 }
    val keyboardController = LocalSoftwareKeyboardController.current
    val clipboardManager = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val salt = LocalUiEngine.current == UiEngine.SALT
    var showLyricRenderConfig by remember { mutableStateOf(false) }
    val details = viewModel.candidatePreview
    val playMusic = LocalPlayMusic.current
    val audio = navigator.searchAudio
    val pendingSourceId = details.selected?.pluginId
    val pendingSongId = details.selected?.id
    val selectedCandidate = uiState.results[pendingSourceId]?.firstOrNull { it.song.id == pendingSongId }
    val selectedCandidateKey = selectedCandidate?.song?.resultKey
    val input = selectedCandidate?.takeIf { it.lyrics != null }?.let {
        LyricsUiState(song = it.song, lyricsResult = it.lyrics, songLanguage = songLanguage)
    }
    val preview = details.preview(input ?: LyricsUiState(), lyricConfig)
    val lyricsText = preview.content?.takeIf { it.isNotBlank() }

    val sourceId = uiState.availableSources.getOrNull(pagerState.currentPage - 1)?.id
    CandidateChoicesEffect(details.session, uiState, sourceId)
    CandidateSwitchEffect(details.session, viewModel::loadForAudition, lyricConfig, songLanguage)
    fun returnLyricsToEditor() {
        if (!details.canEditLyrics) return
        val song = preview.song ?: return
        val text = lyricsText ?: return
        details.visible = false
        navigator.returnMetadata(
            LyricsSearchResult(
                title = song.title, artist = song.artist, album = song.album, lyrics = text, date = song.date,
                trackerNumber = null, picUrl = null, pluginId = song.pluginId, pluginName = song.pluginName,
                applyTargets = setOf(MetadataFieldTarget.LYRICS), fields = emptyMap(),
            )
        )
    }
    val applying = details.canEditLyrics && details.session?.applyRequested == true
    LaunchedEffect(applying) { if (applying) returnLyricsToEditor() }

    LaunchedEffect(title, artist, album, date, songLanguage) {
        viewModel.initialize(title, artist, album, date, songLanguage)
    }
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

    val submitSearch = {
        keyboardController?.hide()
        viewModel.onKeywordChanged(searchFieldState.text.toString())
        viewModel.performSearch()
    }
    val onCandidateClick: (LyricsSearchCandidateUi) -> Unit = { candidate ->
        details.open(candidate.song)
        if (candidate.lyrics == null) viewModel.loadLyrics(candidate.song.pluginId, candidate)
    }

    val topAppBarScrollBehavior = rememberPageScrollBehavior()
    val searchField: @Composable (Modifier) -> Unit = { fieldModifier ->
        SearchBar(
            state = searchFieldState,
            placeholder = stringResource(R.string.search_lyrics_placeholder),
            onSearch = { submitSearch() },
            modifier = fieldModifier,
            actions = {
                Spacer(Modifier.width(8.dp))
                if (salt) SearchLyricsActionsSalt(submitSearch)
                else SearchLyricsActionsMiuix(submitSearch)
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
        SearchLyricsContent(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            scrollBehavior = scrollBehavior,
            uiState = uiState,
            pagerState = pagerState,
            onSearch = viewModel::performSearch,
            onLoadMore = viewModel::loadNextPage,
            loadingIndicator = if (salt) {
                { SearchLyricsLoadingSalt(it) }
            } else {
                { SearchLyricsLoadingMiuix(it) }
            },
            paginationFooter = if (salt) {
                { action -> SearchLyricsPaginationFooterSalt(action) }
            } else {
                { action -> SearchLyricsPaginationFooterMiuix(action) }
            },
            loadingMore = if (salt) {
                { SearchLyricsLoadingMoreSalt() }
            } else {
                { SearchLyricsLoadingMoreMiuix() }
            },
            onCandidateClick = onCandidateClick
        )
    }
    if (salt) SearchLyricsSaltShell(
        title = stringResource(R.string.action_search_lyrics),
        onBack = { navigator.back() },
        onOpenLyricsSettings = { showLyricRenderConfig = true },
        searchField = searchField,
        sourceTabs = sourceTabs,
        content = { padding -> content(padding, topAppBarScrollBehavior) },
    ) else SearchLyricsMiuixShell(
        title = stringResource(R.string.action_search_lyrics),
        onBack = { navigator.back() },
        scrollBehavior = topAppBarScrollBehavior,
        onOpenLyricsSettings = { showLyricRenderConfig = true },
        searchField = searchField,
        sourceTabs = sourceTabs,
        content = { padding -> content(padding, topAppBarScrollBehavior) },
    )

    val copySelectedLyrics: () -> Unit = {
        if (lyricsText != null) {
            scope.launch { clipboardManager.setClipEntry(ClipEntry(ClipData.newPlainText("copy lyrics", lyricsText))) }
        }
    }
    ActionBottomSheet(
        show = details.visible && !details.listening && !applying,
        title = selectedCandidate?.song?.title ?: details.selected?.title,
        enableNestedScroll = false,
        // 歌词正文交给外壳补 RoundedColumn 分组；卡片内不放按钮，复制与设置都在顶栏。
        groupContent = true,
        // 歌词预览自带滚动（与 enableNestedScroll=false 一致），Salt 下不再叠加外壳滚动。
        scrollContent = false,
        onDismissRequest = { details.visible = false },
        onDismissFinished = details::clear,
        tools = {
            val buttonStyle = PillButtonDefaults.style(if (salt) PillButtonSize.Medium else PillButtonSize.Large)
            SheetActionBar(
                leading = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PillButton(
                            text = stringResource(R.string.settings_title),
                            onClick = { showLyricRenderConfig = true },
                            style = buttonStyle,
                        )
                        Spacer(Modifier.width(8.dp))
                        PillButton(
                            text = stringResource(R.string.audition_listen),
                            enabled = lyricsText != null && audio != null && lyricConfig != null,
                            style = buttonStyle,
                            onClick = listen@{
                                val config = lyricConfig ?: return@listen
                                val song = preview.song ?: return@listen
                                if (audio == null || lyricsText == null) return@listen
                                val session = details.prepareAudition(
                                    song, lyricsText, config, uiState.availableSources, uiState.resultsFor(sourceId).map { it.song },
                                )
                                playMusic(audio.copy(audition = session))
                            },
                        )
                        if (salt) SaltIconButton(
                            icon = LucideIcons.Copy,
                            label = stringResource(R.string.action_copy_lyrics),
                            enabled = lyricsText != null,
                            onClick = copySelectedLyrics,
                        )
                    }
                },
                trailing = {
                    if (details.canEditLyrics) {
                        PillButton(
                            text = stringResource(R.string.apply_lyrics_only_action),
                            enabled = lyricsText != null,
                            onClick = ::returnLyricsToEditor,
                            style = buttonStyle
                        )
                    }
                },
            )
        },
        content = {
            LyricsPreviewPane(
                lyricsText = lyricsText,
                isLoading = selectedCandidateKey in uiState.loadingCandidateKeys || preview.isLoading,
                error = preview.error ?: selectedCandidateKey?.let { uiState.candidateErrors[it] },
                loadingText = stringResource(R.string.lyrics_loading),
                failedText = stringResource(R.string.fetch_lyrics_failed),
                emptyText = stringResource(R.string.lyrics_empty),
                onCopyLyrics = copySelectedLyrics,
                modifier = Modifier.height(420.dp),
                // Salt 的复制入口在顶栏；正文内边距由外壳的 groupContent 提供。
                showCopyAction = !salt,
                contentPadding = if (salt) PaddingValues(0.dp) else PaddingValues(12.dp),
            )
        }
    )
    LyricsRenderConfigBottomSheet(
        show = showLyricRenderConfig,
        config = lyricConfig,
        onDismissRequest = { showLyricRenderConfig = false },
        onLyricFormatChange = viewModel::setLyricFormat,
        onRomaEnabledChange = viewModel::setRomaEnabled,
        onLineOrderChange = viewModel::setLyricLineOrder,
        onTranslationEnabledChange = viewModel::setTranslationEnabled,
        onOnlyTranslationIfAvailableChange = viewModel::setOnlyTranslationIfAvailable,
        onRemoveEmptyLinesChange = viewModel::setRemoveEmptyLines,
        onConversionModeChange = viewModel::setConversionMode
    )
}

private fun LyricsSearchUiState.resultsFor(sourceId: String?) =
    if (sourceId == null) availableSources.flatMap { results[it.id].orEmpty() } else results[sourceId].orEmpty()

/** 首个来源返回就能试听，其余来源返回后仍按搜索页的来源顺序补齐。 */
@Composable
internal fun CandidateChoicesEffect(
    session: LyricsAudition.Candidate?,
    state: LyricsSearchUiState,
    sourceId: String?,
) {
    if (session == null) return
    LaunchedEffect(session, state.availableSources, state.results, sourceId) {
        session.updateChoices(state.resultsFor(sourceId).map { it.song })
    }
}

@Composable
private fun SearchLyricsContent(
    modifier: Modifier,
    contentPadding: PaddingValues,
    scrollBehavior: PageScrollBehavior,
    uiState: LyricsSearchUiState,
    pagerState: PagerState,
    onSearch: () -> Unit,
    onLoadMore: (String?) -> Unit,
    loadingIndicator: @Composable (Dp) -> Unit,
    paginationFooter: @Composable (SearchLyricsPaginationAction) -> Unit,
    loadingMore: @Composable () -> Unit,
    onCandidateClick: (LyricsSearchCandidateUi) -> Unit
) {
    val stateModifier = Modifier.fillMaxSize().padding(contentPadding)

    Column(modifier = modifier) {
        when {
            uiState.isInitializing -> {
                Box(stateModifier, Alignment.Center) { loadingIndicator(32.dp) }
                return@Column
            }
            uiState.availableSources.isEmpty() -> {
                IllustratedEmptyState(
                    illustration = { PluginsIllustration(it) },
                    title = stringResource(R.string.lyrics_source_empty),
                    modifier = stateModifier,
                )
                return@Column
            }
        }

        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            val source = if (page == 0) null else uiState.availableSources.getOrNull(page - 1)
            val sourceIds = if (source == null) uiState.availableSources.map { it.id } else listOf(source.id)
            val results = uiState.resultsFor(source?.id)
            val isLoading = sourceIds.any { it in uiState.loadingSourceIds }
            val error = sourceIds.firstNotNullOfOrNull { uiState.errors[it] }
            val loadMoreError = sourceIds.firstNotNullOfOrNull { sourceId -> uiState.loadMoreErrors[sourceId]?.let { sourceId to it } }
            val isLoadingMore = sourceIds.any { it in uiState.loadingMoreSourceIds }
            val canLoadMore = sourceIds.any { uiState.hasMoreBySource[it] == true }
            when {
                isLoading && results.isEmpty() -> Box(stateModifier, Alignment.Center) { loadingIndicator(32.dp) }
                error != null && results.isEmpty() -> IllustratedEmptyState(
                    illustration = { LoadErrorIllustration(it) },
                    title = stringResource(R.string.load_failed),
                    summary = error.asString(),
                    modifier = stateModifier,
                    actionText = stringResource(R.string.refresh),
                    icon = LucideIcons.RefreshCw,
                    onAction = onSearch,
                )
                results.isEmpty() -> IllustratedEmptyState(
                    illustration = { LyricsIllustration(it) },
                    title = stringResource(R.string.search_no_results),
                    modifier = stateModifier,
                )
                else -> LyricsSearchResultList(
                    contentPadding = contentPadding,
                    scrollBehavior = scrollBehavior,
                    active = page == pagerState.currentPage,
                    results = results,
                    searchKeyword = uiState.searchKeyword,
                    canLoadMore = canLoadMore,
                    isLoadingMore = isLoadingMore,
                    loadMoreError = loadMoreError?.second,
                    loadingIndicator = loadingIndicator,
                    paginationFooter = paginationFooter,
                    loadingMore = loadingMore,
                    onLoadMore = { onLoadMore(loadMoreError?.first ?: source?.id) },
                    onCandidateClick = onCandidateClick
                )
            }
        }
    }
}

@Composable
private fun LyricsSearchResultList(
    contentPadding: PaddingValues,
    scrollBehavior: PageScrollBehavior,
    active: Boolean,
    results: List<LyricsSearchCandidateUi>,
    searchKeyword: String,
    canLoadMore: Boolean,
    isLoadingMore: Boolean,
    loadMoreError: UiMessage?,
    loadingIndicator: @Composable (Dp) -> Unit,
    paginationFooter: @Composable (SearchLyricsPaginationAction) -> Unit,
    loadingMore: @Composable () -> Unit,
    onLoadMore: () -> Unit,
    onCandidateClick: (LyricsSearchCandidateUi) -> Unit
) {
    val listState = rememberLazyListState()
    BindMiuixTopBarScrollState(scrollBehavior, active) { listState.canScrollBackward }
    val firstResultKey = results.firstOrNull()?.song?.resultKey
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
        modifier = Modifier.fillMaxSize().pageScroll(scrollBehavior, active),
        contentPadding = scaffoldContentPadding(contentPadding, topExtra = 2.dp, bottomExtra = 2.dp, horizontalExtra = 12.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(2.dp)
    ) {
        items(results, key = { it.song.resultKey }) { candidate ->
            SearchResultItem(candidate.song, showCover = false, showExtendedMetadata = false, onClick = { onCandidateClick(candidate) })
        }
        when {
            isLoadingMore -> item(key = "lyrics_search_loading_more") { loadingMore() }
            loadMoreError != null -> item(key = "lyrics_search_load_more_error") {
                paginationFooter(SearchLyricsPaginationAction.LoadMoreError(onLoadMore))
            }
            canLoadMore -> item(key = "lyrics_search_load_more") {
                paginationFooter(SearchLyricsPaginationAction.LoadMore(onLoadMore))
            }
        }
    }
}

internal sealed interface SearchLyricsPaginationAction {
    val onClick: () -> Unit
    class LoadMore(override val onClick: () -> Unit) : SearchLyricsPaginationAction
    class LoadMoreError(override val onClick: () -> Unit) : SearchLyricsPaginationAction
}
