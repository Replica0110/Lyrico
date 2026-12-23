package com.lonx.lyrico.ui.screens.library

import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Job

/** Theme-owned scroll feedback and refresh rendering for the shared library content. */
internal interface LibraryPageContent {
    @Composable fun scrollbarColor(): Color
    @Composable fun scrollModifier(): Modifier
    @Composable fun overscrollEffect(): OverscrollEffect?

    @Composable
    fun RefreshContainer(
        isRefreshing: Boolean,
        onRefresh: () -> Unit,
        modifier: Modifier,
        contentPadding: PaddingValues,
        content: @Composable () -> Unit,
    )
}

@Composable
internal fun LibraryPageContent.Refresh(
    isRefreshing: Boolean,
    onRefresh: () -> Job,
    modifier: Modifier,
    contentPadding: PaddingValues,
    content: @Composable () -> Unit,
) {
    // 松手时就保持刷新状态。异步入队、停止旧查询后，页面的 refreshing 才会变为 true。
    var request by remember { mutableStateOf<Job?>(null) }
    val active = request
    if (active != null) {
        LaunchedEffect(active) {
            active.join()
            request = null
        }
    }
    RefreshContainer(
        isRefreshing = isRefreshing || active != null,
        onRefresh = {
            if (!isRefreshing && request == null) request = onRefresh()
        },
        modifier = modifier,
        contentPadding = contentPadding,
        content = content,
    )
}
