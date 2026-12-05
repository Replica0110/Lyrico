@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.library

import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.moriafly.salt.ui.SaltTheme

internal object LibraryPageContentSalt : LibraryPageContent {
    @Composable
    override fun scrollbarColor(): Color = SaltTheme.colors.subText

    @Composable
    override fun scrollModifier(): Modifier = Modifier

    @Composable
    override fun overscrollEffect(): OverscrollEffect? = rememberOverscrollEffect()

    @Composable
    override fun Refresh(
        isRefreshing: Boolean,
        onRefresh: () -> Unit,
        modifier: Modifier,
        contentPadding: PaddingValues,
        refreshTexts: List<String>,
        content: @Composable () -> Unit,
    ) {
        LibraryPullToRefreshSalt(isRefreshing, onRefresh, modifier, contentPadding, content)
    }
}
