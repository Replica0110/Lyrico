package com.lonx.lyrico.ui.screens.library

import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.settings.BottomBarStyle
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.effect.LocalUiAppearance
import com.lonx.lyrico.ui.components.effect.usesGlassNavigation
import com.lonx.lyrico.ui.components.fab.GlassFabBackdrop
import com.lonx.lyrico.ui.navigation.AppNavigator
import com.lonx.lyrico.ui.navigation.LocalSearchDestination
import com.lonx.lyrico.ui.screens.artist.ArtistBatchSelectionActions
import com.lonx.lyrico.ui.screens.batch.SongBatchSelectionActions
import com.lonx.lyrico.ui.theme.LocalUiEngine
import kotlin.math.absoluteValue
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.viewmodel.koinActivityViewModel
import top.yukonga.miuix.kmp.glass.rememberGlassNavigationRailState
import top.yukonga.miuix.kmp.utils.springAnimateToPage


internal fun useLibraryRail(width: Dp, height: Dp, engine: UiEngine): Boolean =
    if (engine == UiEngine.MIUIX) width > height else height < 520.dp

@SuppressLint("LocalContextGetResourceValueCall")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryHomeScreen(navigator: AppNavigator) {
    val tabs = remember { LibraryTab.entries.toList() }
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()
    val viewModel: SongListViewModel = koinActivityViewModel()
    val selectionViewModel: SongSelectionViewModel = koinViewModel()
    val artistSelectionViewModel: com.lonx.lyrico.ui.screens.artist.ArtistSelectionViewModel =
        koinViewModel()
    val artistEditor: com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterEditViewModel = koinViewModel()
    val artistSelectionMode by artistSelectionViewModel.isSelectionMode.collectAsState()

    val appearance = LocalUiAppearance.current
    val engine = LocalUiEngine.current
    val floatingBottomBarEnabled = when (engine) {
        UiEngine.MIUIX -> appearance.miuixBottomBar
        UiEngine.SALT -> appearance.saltBottomBar
    } == BottomBarStyle.FLOATING
    val page by viewModel.page.collectAsState()
    val isSelectionMode by selectionViewModel.isSelectionMode.collectAsState(initial = false)
    val selectedSongUris by selectionViewModel.selectedSongUris.collectAsState()
    var isFabMenuExpanded by remember { mutableStateOf(false) }
    var bottomBarPadding by remember { mutableStateOf(0.dp) }

    val pagerContent =
        remember(tabs, pagerState, navigator, artistSelectionViewModel, artistEditor) {
            movableContentOf<Modifier> { modifier ->
                LibraryHomePager(
                    tabs,
                    pagerState,
                    navigator,
                    artistSelectionViewModel,
                    artistEditor,
                    modifier,
                )
            }
        }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val glassNavigation = appearance.usesGlassNavigation(engine)
        val useNavigationRail = useLibraryRail(maxWidth, maxHeight, engine)
        val selectedTab = tabs[pagerState.targetPage]
        val selecting = (isSelectionMode && selectedTab == LibraryTab.Songs) ||
            (artistSelectionMode && selectedTab == LibraryTab.Artists)
        val rail = if (useNavigationRail && glassNavigation) {
            val expanded = maxWidth >= 1200.dp
            val state = rememberGlassNavigationRailState(initialExpanded = expanded)
            LaunchedEffect(expanded) { state.expanded = expanded }
            state
        } else null

        BackHandler(
            enabled = isFabMenuExpanded || selecting
        ) {
            if (isFabMenuExpanded) {
                isFabMenuExpanded = false
            } else if (selectedTab == LibraryTab.Artists) {
                artistSelectionViewModel.exitSelectionMode()
            } else {
                selectionViewModel.exitSelectionMode()
            }
        }

        fun selectTab(tab: LibraryTab) {
            scope.launch {
                selectionViewModel.exitSelectionMode()
                artistSelectionViewModel.exitSelectionMode()
                isFabMenuExpanded = false
                when {
                    rail?.expanded == true -> pagerState.scrollToPage(tab.ordinal)
                    engine == UiEngine.MIUIX -> pagerState.springAnimateToPage(tab.ordinal)
                    else -> pagerState.animateScrollToPage(tab.ordinal)
                }
            }
        }

        GlassFabBackdrop(
            background = {
                LibraryHomePresentation(
                    tabs = tabs,
                    selectedTab = selectedTab,
                    useNavigationRail = useNavigationRail,
                    glassRail = rail,
                    selecting = selecting,
                    floatingBottomBarEnabled = floatingBottomBarEnabled,
                    onTabSelected = ::selectTab,
                    onSearch = { navigator.navigate(LocalSearchDestination) },
                    onBottomPaddingChange = { bottomBarPadding = it },
                    content = pagerContent,
                )
            },
            overlay = {
                ArtistBatchSelectionActions(
                    selection = artistSelectionViewModel,
                    editor = artistEditor,
                    visible = selectedTab == LibraryTab.Artists,
                    expanded = isFabMenuExpanded,
                    modifier = Modifier.padding(bottom = bottomBarPadding),
                    onExpandedChange = { isFabMenuExpanded = it },
                )

                SongBatchSelectionActions(
                    navigator = navigator,
                    songs = page.items,
                    show = isSelectionMode && selectedTab == LibraryTab.Songs,
                    expanded = isFabMenuExpanded,
                    selectedSongUris = selectedSongUris,
                    modifier = Modifier.padding(bottom = bottomBarPadding),
                    onExpandedChange = { isFabMenuExpanded = it },
                    onSetSelectionUris = selectionViewModel::setSelectionUris,
                    onBatchDelete = selectionViewModel::batchDelete,
                    onBatchShare = selectionViewModel::batchShare,
                )
            },
        )
    }
}

@Composable
private fun LibraryHomePager(
    tabs: List<LibraryTab>,
    pagerState: androidx.compose.foundation.pager.PagerState,
    navigator: AppNavigator,
    artistSelectionViewModel: com.lonx.lyrico.ui.screens.artist.ArtistSelectionViewModel,
    artistEditor: com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterEditViewModel,
    modifier: Modifier = Modifier,
) {
    HorizontalPager(
        state = pagerState,
        userScrollEnabled = false,
        modifier = modifier,
    ) { page ->
        val pageModifier = Modifier.fillMaxSize()
        val animatedModifier = if (LocalUiEngine.current == UiEngine.SALT) {
            pageModifier.graphicsLayer {
                val distance = (pagerState.currentPage - page + pagerState.currentPageOffsetFraction)
                    .absoluteValue.coerceAtMost(1f)
                val scale = 1f - distance * 0.02f
                alpha = 1f - distance * 0.22f
                scaleX = scale
                scaleY = scale
            }
        } else {
            pageModifier
        }
        Box(animatedModifier) {
            when (tabs[page]) {
                LibraryTab.Songs -> SongsPage(navigator = navigator)
                LibraryTab.Artists ->
                    ArtistsPage(
                        navigator = navigator,
                        selectionViewModel = artistSelectionViewModel,
                        editor = artistEditor,
                    )
                LibraryTab.Albums -> AlbumsPage(navigator = navigator)
            }
        }
    }
}
