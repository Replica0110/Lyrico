package com.lonx.lyrico.ui.screens.search

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarContainer
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import com.lonx.lyrico.ui.components.bar.SearchBar
import com.lonx.lyrico.ui.components.bar.SongSelectionTopAppBar
import com.lonx.lyrico.ui.components.bar.miuixTopBarSource
import com.lonx.lyrico.ui.components.bar.rememberMiuixTopBarBackdrop
import com.lonx.lyrico.ui.components.effect.FloatingSearchSurfaceMiuix
import com.lonx.lyrico.ui.components.effect.LocalFloatingSearchSurfaceMiuix
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.screens.library.SongSelectionViewModel
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold

@Composable
internal fun LocalSearchMiuixShell(
    title: String,
    isSelectionMode: Boolean,
    visibleSongs: List<SongListRow>,
    selectedSongUris: Set<String>,
    selectionViewModel: SongSelectionViewModel,
    topAppBarScrollBehavior: PageScrollBehavior,
    onBack: () -> Unit,
    searchState: TextFieldState,
    onSearch: (String) -> Unit,
    searchTabs: List<LocalSearchTab>,
    tabsReady: Boolean,
    pagerState: PagerState,
    onTabSelected: (Int) -> Unit,
    pages: @Composable (PaddingValues) -> Unit,
) {
    val topBarBackdrop = rememberMiuixTopBarBackdrop(enabled = true)
    val searchSurface = remember(topBarBackdrop, topAppBarScrollBehavior) {
        FloatingSearchSurfaceMiuix(topBarBackdrop?.miuix, topAppBarScrollBehavior)
    }
    Scaffold(
        topBar = {
            MiuixTopBarContainer(topBarBackdrop) {
                Column {
                    AnimatedContent(
                        targetState = isSelectionMode,
                        label = "LocalSearchTopBarAnimation",
                        transitionSpec = {
                            val animationDuration = 300
                            val enter = fadeIn(tween(animationDuration)) + slideInVertically(
                                animationSpec = tween(animationDuration, easing = FastOutSlowInEasing),
                                initialOffsetY = { -it / 3 }
                            )
                            val exit = fadeOut(tween(animationDuration)) + slideOutVertically(
                                animationSpec = tween(animationDuration, easing = FastOutSlowInEasing),
                                targetOffsetY = { -it / 3 }
                            )
                            (enter togetherWith exit).using(SizeTransform(clip = false))
                        }
                    ) { selectionMode ->
                        if (selectionMode) {
                            SongSelectionTopAppBar(
                                songs = visibleSongs,
                                selectedSongUris = selectedSongUris,
                                scrollBehavior = topAppBarScrollBehavior,
                                onSelectAll = selectionViewModel::selectAll,
                                onDeselectAll = selectionViewModel::deselectAll,
                                onClose = selectionViewModel::exitSelectionMode
                            )
                        } else {
                            MiuixTopAppBar(
                                title = title,
                                navigationIcon = {
                                    MiuixTopBarIconButton(onClick = onBack) {
                                        Icon(LucideIcons.ArrowLeft, stringResource(R.string.action_back))
                                    }
                                },
                                scrollBehavior = topAppBarScrollBehavior
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = !isSelectionMode,
                        enter = expandVertically(tween(300, easing = FastOutSlowInEasing)) +
                            slideInVertically(
                                animationSpec = tween(300, easing = FastOutSlowInEasing),
                                initialOffsetY = { -it / 3 }
                            ) + fadeIn(tween(300)),
                        exit = shrinkVertically(tween(300, easing = FastOutSlowInEasing)) +
                            slideOutVertically(
                                animationSpec = tween(300, easing = FastOutSlowInEasing),
                                targetOffsetY = { -it / 3 }
                            ) + fadeOut(tween(300))
                    ) {
                        CompositionLocalProvider(LocalFloatingSearchSurfaceMiuix provides searchSurface) {
                            Column {
                                SearchBar(
                                    state = searchState,
                                    placeholder = stringResource(R.string.local_search_hint),
                                    onSearch = onSearch,
                                    autoFocus = true,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                                LocalSearchPillTabRow(
                                    tabs = searchTabs,
                                    ready = tabsReady,
                                    selectedTabIndex = pagerState.targetPage,
                                    onTabSelected = onTabSelected,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(Modifier.fillMaxSize().miuixTopBarSource(topBarBackdrop)) { pages(paddingValues) }
    }
}
