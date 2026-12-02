package com.lonx.lyrico.ui.components.tabs

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.search.SearchSourceTabStyle
import com.lonx.lyrico.ui.theme.LocalUiEngine

/** 搜索结果页的搜索源胶囊标签。 */
data class SourcePillTab(
    val label: String,
    val iconPath: String? = null,
    val imageVector: ImageVector? = null,
)

/** 按当前界面主题分发到各自的实现。 */
@Composable
fun SourcePillTabRow(
    tabs: List<SourcePillTab>,
    selectedTabIndex: Int,
    tabStyle: SearchSourceTabStyle,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> SourcePillTabRowSalt(tabs, selectedTabIndex, tabStyle, onTabSelected, modifier, enabled)
        UiEngine.MIUIX -> SourcePillTabRowMiuix(tabs, selectedTabIndex, tabStyle, onTabSelected, modifier, enabled)
    }
}
