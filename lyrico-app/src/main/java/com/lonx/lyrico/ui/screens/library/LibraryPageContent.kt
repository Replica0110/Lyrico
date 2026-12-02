package com.lonx.lyrico.ui.screens.library

import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/** Theme-owned scroll feedback and refresh rendering for the shared library content. */
internal interface LibraryPageContent {
    @Composable fun scrollbarColor(): Color
    @Composable fun scrollModifier(): Modifier
    @Composable fun overscrollEffect(): OverscrollEffect?

    @Composable
    fun Refresh(
        isRefreshing: Boolean,
        onRefresh: () -> Unit,
        modifier: Modifier,
        contentPadding: PaddingValues,
        refreshTexts: List<String>,
        content: @Composable () -> Unit,
    )
}
