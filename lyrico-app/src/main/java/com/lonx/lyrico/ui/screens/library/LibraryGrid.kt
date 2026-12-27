package com.lonx.lyrico.ui.screens.library

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

@Composable
internal fun <S> rememberLibraryGridState(sort: S, itemCount: Int): LazyGridState {
    val state = rememberLazyGridState()
    var previousSort by remember(state, itemCount) { mutableStateOf(sort) }
    SideEffect {
        // 仅在切换排序时按当前位置重新排布，避免倒序后跟随原首项跳到列表末尾。
        if (previousSort != sort) {
            state.requestScrollToItem(state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset)
            previousSort = sort
        }
    }
    return state
}

internal inline fun <T> gridSectionStarts(
    items: List<T>,
    columns: Int,
    section: (T) -> String,
): Map<String, Int> = buildMap {
    items.forEachIndexed { index, item ->
        getOrPut(section(item)) { index - index % columns }
    }
}
