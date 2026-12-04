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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.settings.BottomBarStyle
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.effect.LocalUiAppearance
import com.lonx.lyrico.ui.components.fab.GlassFabBackdrop
import com.lonx.lyrico.ui.screens.artist.ArtistBatchSelectionActions
import com.lonx.lyrico.ui.screens.batch.SongBatchSelectionActions
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlin.math.absoluteValue
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinActivityViewModel


@SuppressLint("LocalContextGetResourceValueCall")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Destination<RootGraph>(start = true, route = "library_home")
fun LibraryHomeScreen(navigator: DestinationsNavigator) {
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
    val floatingBottomBarEnabled = when (LocalUiEngine.current) {
        UiEngine.MIUIX -> appearance.miuixBottomBar
        UiEngine.SALT -> appearance.saltBottomBar
    } == BottomBarStyle.FLOATING
    val songs by viewModel.songs.collectAsState()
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
        val useNavigationRail = maxHeight < 520.dp
        val selectedTab = tabs[pagerState.targetPage]

        BackHandler(
            enabled =
                isFabMenuExpanded ||
                    (isSelectionMode && selectedTab == LibraryTab.Songs) ||
                    (artistSelectionMode && selectedTab == LibraryTab.Artists)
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
                pagerState.animateScrollToPage(tab.ordinal)
            }
        }

        GlassFabBackdrop(
            background = {
                LibraryHomePresentation(
                    tabs = tabs,
                    selectedTab = selectedTab,
                    useNavigationRail = useNavigationRail,
                    floatingBottomBarEnabled = floatingBottomBarEnabled,
                    onTabSelected = ::selectTab,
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
                    songs = songs,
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
    navigator: DestinationsNavigator,
    artistSelectionViewModel: com.lonx.lyrico.ui.screens.artist.ArtistSelectionViewModel,
    artistEditor: com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterEditViewModel,
    modifier: Modifier = Modifier,
) {
    HorizontalPager(
        state = pagerState,
        userScrollEnabled = false,
        modifier = modifier,
    ) { page ->
        val pageOffset =
            (pagerState.currentPage - page + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f)
        val distance = pageOffset.absoluteValue
        Box(
            modifier =
                Modifier.fillMaxSize().graphicsLayer {
                    val scale = 1f - distance * 0.02f
                    alpha = 1f - distance * 0.22f
                    scaleX = scale
                    scaleY = scale
                }
        ) {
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
