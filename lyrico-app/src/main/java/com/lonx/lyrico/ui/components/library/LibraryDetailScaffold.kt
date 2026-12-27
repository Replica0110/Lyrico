package com.lonx.lyrico.ui.components.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.bar.PageScrollBar
import com.lonx.lyrico.ui.components.bar.SelectionTopBarState
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.theme.LocalUiEngine

@Composable
internal fun LibraryDetailScaffold(
    name: String,
    relatedTab: String,
    selection: SelectionTopBarState?,
    onBack: () -> Unit,
    actions: @Composable () -> Unit,
    header: @Composable () -> Unit,
    songs: LazyGridScope.() -> Unit,
    related: @Composable () -> LibraryDetailGrid,
) {
    val tabs = listOf(stringResource(R.string.artist_tab_songs), relatedTab)
    val detail = LibraryDetailLayout(
        name, tabs, rememberPagerState { tabs.size }, selection, songs, related,
    )
    when (LocalUiEngine.current) {
        UiEngine.MIUIX -> LibraryDetailScaffoldMiuix(detail, onBack, actions, header)
        UiEngine.SALT -> LibraryDetailScaffoldSalt(detail, onBack, actions, header)
    }
}

internal class LibraryDetailGrid(
    val columns: Int = 1,
    val content: LazyGridScope.() -> Unit,
)

internal class LibraryDetailLayout(
    val name: String,
    val tabs: List<String>,
    val pager: PagerState,
    val selection: SelectionTopBarState?,
    private val songs: LazyGridScope.() -> Unit,
    private val related: @Composable () -> LibraryDetailGrid,
) {
    fun closeSelectionIfLeavingSongs(index: Int) {
        if (index != 0) selection?.onClose?.invoke()
    }

    @Composable
    fun Pages(
        padding: PaddingValues,
        modifier: Modifier = Modifier,
        onThumbScroll: (Int) -> Unit = {},
        scrollModifier: @Composable (LazyGridState, Boolean) -> Modifier = { _, _ -> Modifier },
    ) {
        HorizontalPager(
            state = pager,
            modifier = modifier.fillMaxSize(),
            // 歌曲行保留双向滑选，切页只由标签栏触发。
            userScrollEnabled = false,
            overscrollEffect = null,
        ) { page ->
            // 相关页的列表和布局设置只在该页进入组合后订阅。
            val items = if (page == 0) LibraryDetailGrid(content = songs) else related()
            val columns = items.columns
            val grid = rememberLazyGridState()
            val gap = if (columns > 1) 12.dp else 0.dp
            Box(Modifier.fillMaxSize()) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    state = grid,
                    modifier = Modifier.fillMaxSize().then(scrollModifier(grid, page == pager.currentPage)),
                    contentPadding = scaffoldContentPadding(
                        padding,
                        topExtra = 6.dp,
                        bottomExtra = if (selection != null) 88.dp else 12.dp,
                        horizontalExtra = if (columns > 1) 16.dp else 0.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalArrangement = Arrangement.spacedBy(gap),
                    overscrollEffect = if (LocalUiEngine.current == UiEngine.SALT) rememberOverscrollEffect() else null,
                    content = items.content,
                )
                PageScrollBar(
                    state = grid,
                    contentPadding = padding,
                    modifier = Modifier.align(Alignment.CenterEnd),
                    onScroll = onThumbScroll,
                )
            }
        }
    }
}
