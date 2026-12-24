@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.field

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.LoadErrorIllustration
import com.lonx.lyrico.ui.components.library.illustration.SongsIllustration
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.components.tabs.AppTabs
import com.moriafly.salt.ui.Button
import com.moriafly.salt.ui.ButtonAppearance
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text


@Composable
internal fun FieldSongsSalt(
    state: FieldSongsPresentationState,
    actions: FieldSongsActions,
    pagerState: PagerState,
) {
    PageScaffold(
        title = state.title,
        onBack = actions.onBack,
        selection = state.selection,
    ) { padding ->
        // Salt 顶栏是透明模糊的 BasicScreen，内容顶部会被标题栏区域裁掉：
        // 整列先让开标题栏高度，Tab 才显示得出来（与插件管理页同一做法）。
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldContentPadding(paddingValues = padding))
        ) {
            if (!state.isSelectionMode) {
                AppTabs(
                    tabs = state.tabLabels,
                    selectedIndex = pagerState.currentPage,
                    onSelected = actions.onTabSelected,
                )
            }
            FieldSongsPager(
                pagerState = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                FieldSongsPageContentSalt(
                    songs = songsForPage(state, page),
                    state = state,
                    actions = actions,
                    padding = PaddingValues(bottom = if (state.isSelectionMode) 88.dp else 12.dp),
                )
            }
        }
    }
}

@Composable
private fun FieldSongsPageContentSalt(
    songs: List<SongListRow>,
    state: FieldSongsPresentationState,
    actions: FieldSongsActions,
    padding: PaddingValues,
) {
    val listState = rememberLazyListState()
    when {
        state.isLoading -> Box(
            Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.CircularProgressIndicator(
                modifier = Modifier.size(32.dp),
                color = SaltTheme.colors.highlight,
                trackColor = SaltTheme.colors.stroke,
            )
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
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding,
            overscrollEffect = rememberOverscrollEffect(),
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
                            style = SaltTheme.textStyles.sub,
                            color = SaltTheme.colors.subText,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = actions.onRefresh,
                            text = stringResource(R.string.edit_field_songs_retry),
                            appearance = ButtonAppearance.Plain,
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
