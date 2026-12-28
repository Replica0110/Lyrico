package com.lonx.lyrico.ui.components.sheet

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.lonx.lyrico.ui.components.bar.LocalGlassTopBar
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow

@Composable
internal fun MiuixSheetTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val backdrop = LocalMiuixBackdrop.current
    if (LocalGlassTopBar.current && backdrop != null) {
        GlassSegmentedTabRow(
            tabs = labels,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            backdrop = backdrop,
            modifier = Modifier.fillMaxWidth(),
        )
    } else {
        TabRowWithContour(tabs = labels, selectedTabIndex = selectedIndex, onTabSelected = onSelect)
    }
}
