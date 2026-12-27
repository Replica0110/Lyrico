package com.lonx.lyrico.ui.screens.library

import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

internal object LibraryPageContentSalt : LibraryPageContent {
    @Composable
    override fun scrollModifier(): Modifier = Modifier

    @Composable
    override fun overscrollEffect(): OverscrollEffect? = rememberOverscrollEffect()

    @Composable
    override fun RefreshContainer(
        isRefreshing: Boolean,
        onRefresh: () -> Unit,
        modifier: Modifier,
        contentPadding: PaddingValues,
        content: @Composable () -> Unit,
    ) {
        LibraryPullToRefreshSalt(isRefreshing, onRefresh, modifier, contentPadding, content)
    }
}
