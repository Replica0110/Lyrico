package com.lonx.lyrico.ui.screens.library

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.Modifier
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import com.lonx.lyrico.ui.components.scaffold.pageOverscrollMiuix
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

internal class LibraryPageContentMiuix(private val scrollBehavior: PageScrollBehavior) : LibraryPageContent {
    @Composable
    override fun scrollbarColor(): Color = MiuixTheme.colorScheme.onSurfaceVariantActions

    @Composable
    override fun scrollModifier(): Modifier = Modifier.scrollEndHaptic().pageOverscrollMiuix(scrollBehavior)
        .nestedScroll(scrollBehavior.nestedScrollConnection)

    @Composable
    override fun overscrollEffect(): OverscrollEffect? = null

    @Composable
    override fun Refresh(
        isRefreshing: Boolean,
        onRefresh: () -> Unit,
        modifier: Modifier,
        contentPadding: PaddingValues,
        refreshTexts: List<String>,
        content: @Composable () -> Unit,
    ) {
        LibraryPullToRefreshMiuix(isRefreshing, onRefresh, modifier, contentPadding, refreshTexts, content)
    }
}
