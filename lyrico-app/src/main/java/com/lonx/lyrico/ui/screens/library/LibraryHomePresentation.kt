package com.lonx.lyrico.ui.screens.library

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine
import top.yukonga.miuix.kmp.glass.GlassNavigationRailState


/** Dispatch presentation only; pager, selection, and navigation stay in LibraryHomeScreen. */
@Composable
internal fun LibraryHomePresentation(
    tabs: List<LibraryTab>,
    selectedTab: LibraryTab,
    useNavigationRail: Boolean,
    glassRail: GlassNavigationRailState?,
    selecting: Boolean,
    floatingBottomBarEnabled: Boolean,
    onTabSelected: (LibraryTab) -> Unit,
    onSearch: () -> Unit,
    onBottomPaddingChange: (Dp) -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT ->
            LibraryHomeSalt(
                tabs,
                selectedTab,
                useNavigationRail,
                floatingBottomBarEnabled,
                onTabSelected,
                onBottomPaddingChange,
            ) {
                content(Modifier.fillMaxSize())
            }
        UiEngine.MIUIX ->
            LibraryHomeMiuix(
                glassRail,
                selecting,
                tabs,
                selectedTab,
                useNavigationRail,
                floatingBottomBarEnabled,
                onTabSelected,
                onSearch,
                onBottomPaddingChange,
                content,
            )
    }
}
