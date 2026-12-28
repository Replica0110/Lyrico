package com.lonx.lyrico.ui.components.tabs

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.lonx.lyrico.ui.components.bar.LocalTopBarBackdrop
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import com.lonx.lyrico.ui.components.effect.LocalMiuixPageBackdrop
import com.lonx.lyrico.ui.components.effect.MiuixPanelBackdrop
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow

@Composable
internal fun AppTabsMiuix(
    tabs: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollBehavior: PageScrollBehavior? = null,
) {
    // 固定页签只采样主题底色，弹层采样其下方的页面，顶栏使用独立的滚动内容图层。
    val backdrop = if (scrollBehavior != null) {
        LocalTopBarBackdrop.current
    } else {
        (LocalMiuixBackdrop.current as? MiuixPanelBackdrop)?.parent ?: LocalMiuixPageBackdrop.current
    }
    if (backdrop != null) {
        val floating = scrollBehavior == null || scrollBehavior.isContentScrolled() ||
            scrollBehavior.state.overscrollOffset < -1f
        GlassSegmentedTabRow(
            tabs = tabs,
            selectedIndex = selectedIndex,
            onSelect = onSelected,
            backdrop = backdrop,
            modifier = modifier,
            surfaceAlpha = if (floating) 1f else 0f,
        )
        return
    }
    Card(modifier) {
        TabRowWithContour(
            tabs = tabs,
            selectedTabIndex = selectedIndex,
            onTabSelected = onSelected,
        )
    }
}
