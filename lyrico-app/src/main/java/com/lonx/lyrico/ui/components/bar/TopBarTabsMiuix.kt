package com.lonx.lyrico.ui.components.bar

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.lonx.lyrico.ui.components.tabs.AppTabsMiuix
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow

@Composable
internal fun MiuixTopBarTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    scrollBehavior: PageScrollBehavior,
    modifier: Modifier = Modifier,
) {
    val backdrop = LocalTopBarBackdrop.current
    if (LocalGlassTopBar.current && backdrop != null) {
        GlassSegmentedTabRow(
            tabs = tabs,
            selectedIndex = selectedIndex,
            onSelect = onSelected,
            backdrop = backdrop,
            modifier = modifier,
            surfaceAlpha = if (scrollBehavior.isContentScrolled() || scrollBehavior.state.overscrollOffset < -1f) 1f else 0f,
        )
    } else {
        AppTabsMiuix(tabs, selectedIndex, onSelected, modifier)
    }
}
