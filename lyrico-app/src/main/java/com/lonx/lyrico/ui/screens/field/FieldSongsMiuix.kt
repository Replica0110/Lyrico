package com.lonx.lyrico.ui.screens.field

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.ui.components.bar.BindMiuixTopBarScrollState
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import com.lonx.lyrico.ui.components.bar.SongSelectionTopAppBar
import com.lonx.lyrico.ui.components.bar.miuixTopBarSource
import com.lonx.lyrico.ui.components.bar.rememberMiuixTopBarBackdrop
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.LoadErrorIllustration
import com.lonx.lyrico.ui.components.library.illustration.SongsIllustration
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.pageOverscrollMiuix
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic


@Composable
internal fun FieldSongsMiuix(
    state: FieldSongsPresentationState,
    actions: FieldSongsActions,
    pagerState: PagerState,
    scrollBehavior: PageScrollBehavior,
) {
    val backdrop = rememberMiuixTopBarBackdrop()
    PageScaffold(
        title = state.title,
        onBack = actions.onBack,
        miuixTopBar = {
            Column {
                AnimatedContent(
                    targetState = state.isSelectionMode,
                    label = "FieldSongsTopBarAnimation",
                    transitionSpec = {
                        val enter = fadeIn(tween(300)) + slideInVertically(
                            tween(300, easing = FastOutSlowInEasing), initialOffsetY = { -it / 3 },
                        )
                        val exit = fadeOut(tween(300)) + slideOutVertically(
                            tween(300, easing = FastOutSlowInEasing), targetOffsetY = { -it / 3 },
                        )
                        (enter togetherWith exit).using(SizeTransform(clip = false))
                    },
                ) { selectionMode ->
                    if (selectionMode) {
                        SongSelectionTopAppBar(
                            songs = currentSongs(state, pagerState.targetPage),
                            selectedSongUris = state.selectedSongUris,
                            scrollBehavior = scrollBehavior,
                            color = Color.Transparent,
                            applyInsets = false,
                            onSelectAll = actions.onSelectAll,
                            onDeselectAll = actions.onDeselectAll,
                            onClose = actions.onExitSelection,
                        )
                    } else {
                        MiuixTopAppBar(
                            title = state.title,
                            color = Color.Transparent,
                            defaultWindowInsetsPadding = false,
                            scrollBehavior = scrollBehavior,
                            navigationIcon = {
                                MiuixTopBarIconButton(onClick = actions.onBack) {
                                    Icon(LucideIcons.ArrowLeft, stringResource(R.string.action_back))
                                }
                            },
                        )
                    }
                }
                AnimatedVisibility(
                    visible = !state.isSelectionMode,
                    enter = expandVertically(tween(300, easing = FastOutSlowInEasing)) + fadeIn(tween(300)),
                    exit = shrinkVertically(tween(300, easing = FastOutSlowInEasing)) + fadeOut(tween(300)),
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 8.dp),
                    ) {
                        TabRowWithContour(
                            tabs = state.tabLabels,
                            selectedTabIndex = pagerState.currentPage,
                            onTabSelected = actions.onTabSelected,
                        )
                    }
                }
            }
        },
    ) { padding ->
        FieldSongsPager(
            pagerState = pagerState,
            modifier = Modifier.fillMaxSize().miuixTopBarSource(backdrop),
        ) { page ->
            FieldSongsPageContentMiuix(
                active = page == pagerState.currentPage,
                songs = songsForPage(state, page),
                state = state,
                actions = actions,
                padding = scaffoldContentPadding(
                    paddingValues = padding,
                    bottomExtra = if (state.isSelectionMode) 88.dp else 12.dp,
                ),
                scrollBehavior = scrollBehavior,
            )
        }
    }
}

@Composable
private fun FieldSongsPageContentMiuix(
    songs: List<SongListRow>,
    active: Boolean,
    state: FieldSongsPresentationState,
    actions: FieldSongsActions,
    padding: PaddingValues,
    scrollBehavior: PageScrollBehavior,
) {
    val listState = rememberLazyListState()
    BindMiuixTopBarScrollState(scrollBehavior, active) { !state.isLoading && songs.isNotEmpty() && listState.canScrollBackward }
    when {
        state.isLoading -> Box(
            Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(size = 32.dp)
        }

        songs.isEmpty() -> IllustratedEmptyState(
            illustration = {
                if (state.loadFailed) LoadErrorIllustration(it) else SongsIllustration(it)
            },
            title = stringResource(if (state.loadFailed) R.string.load_failed else R.string.edit_field_songs_empty),
            summary = if (state.loadFailed) stringResource(R.string.edit_field_songs_load_failed_hint) else null,
            icon = LucideIcons.RefreshCw,
            actionText = if (state.loadFailed) stringResource(R.string.edit_field_songs_retry) else null,
            onAction = actions.onRefresh,
            modifier = Modifier.fillMaxSize().padding(padding),
        )

        else -> LazyColumn(
            state = listState,
            modifier = Modifier
                .scrollEndHaptic()
                .pageOverscrollMiuix(scrollBehavior, active)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .fillMaxSize(),
            contentPadding = padding,
        ) {
            if (state.loadFailed) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.edit_field_songs_load_failed_hint),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            text = stringResource(R.string.edit_field_songs_retry),
                            onClick = actions.onRefresh,
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                    }
                }
            }
            items(songs, key = { it.id }) { song ->
                FieldSongsSongItem(
                    song = song,
                    isSelectionMode = state.isSelectionMode,
                    isSelected = song.uri in state.selectedSongUris,
                    swipeLabel = state.swipeLabel,
                    swipeSecondaryLabel = state.swipeSecondaryLabel,
                    onClick = { actions.onOpenSong(song) },
                    onToggleSelection = { actions.onToggleSelection(song) },
                    onSwipeSelection = { actions.onSwipeSelection(song, songs) },
                    onShowMenu = { actions.onShowMenu(song) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

private fun songsForPage(state: FieldSongsPresentationState, page: Int): List<SongListRow> =
    if (page == 0) state.songsWithField else state.songsWithoutField

private fun currentSongs(state: FieldSongsPresentationState, page: Int): List<SongListRow> = songsForPage(state, page)
