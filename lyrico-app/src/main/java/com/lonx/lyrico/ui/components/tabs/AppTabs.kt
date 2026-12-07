package com.lonx.lyrico.ui.components.tabs

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine

/** 标签栏 Card 外侧的默认间距；调用方可用 outerPadding 覆盖，传 PaddingValues(0.dp) 表示贴边。 */
private val AppTabsOuterPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 8.dp)

@Composable
internal fun AppTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    outerPadding: PaddingValues = AppTabsOuterPadding,
) {
    val tabsModifier = modifier.fillMaxWidth().padding(outerPadding)
    when (LocalUiEngine.current) {
        UiEngine.SALT -> AppTabsSalt(tabs, selectedIndex, onSelected, tabsModifier)
        UiEngine.MIUIX -> AppTabsMiuix(tabs, selectedIndex, onSelected, tabsModifier)
    }
}
