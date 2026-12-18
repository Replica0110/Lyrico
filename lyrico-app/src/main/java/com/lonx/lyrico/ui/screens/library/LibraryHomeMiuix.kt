package com.lonx.lyrico.ui.screens.library

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.settings.MiuixFloatingBarEffect
import com.lonx.lyrico.ui.components.effect.LocalUiAppearance
import com.lonx.lyrico.ui.components.library.ContentBreathingRoom
import com.lonx.lyrico.ui.components.library.LocalLibraryBottomContentPadding
import com.lonx.lyrico.ui.components.scaffold.LocalScaffoldIncludesBottomPadding
import com.lonx.lyrico.ui.components.scaffold.LocalScaffoldIncludesStartPadding
import com.lonx.lyrico.ui.components.scaffold.scaffoldBottomPadding
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun LibraryHomeMiuix(
    tabs: List<LibraryTab>,
    selectedTab: LibraryTab,
    useNavigationRail: Boolean,
    floatingBottomBarEnabled: Boolean,
    onTabSelected: (LibraryTab) -> Unit,
    onBottomPaddingChange: (Dp) -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    if (useNavigationRail) {
        SideEffect { onBottomPaddingChange(0.dp) }
        Row(modifier = Modifier.fillMaxSize()) {
            LibraryNavigationRail(
                tabs = tabs,
                selectedTab = selectedTab,
                onTabSelected = onTabSelected,
            )
            CompositionLocalProvider(
                LocalScaffoldIncludesStartPadding provides false,
                LocalLibraryBottomContentPadding provides 0.dp,
            ) {
                content(Modifier.fillMaxSize())
            }
        }
        return
    }

    val backdrop = if (floatingBottomBarEnabled && LocalUiAppearance.current.miuixFloatingBar == MiuixFloatingBarEffect.GLASS) {
        rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
    } else {
        null
    }
    Scaffold(
        bottomBar = {
            if (floatingBottomBarEnabled) {
                LibraryFloatingNavigationBar(
                    backdrop = backdrop,
                    tabs = tabs,
                    selectedTab = selectedTab,
                    onTabSelected = onTabSelected,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            } else {
                LibraryBottomNavigationBar(
                    tabs = tabs,
                    selectedTab = selectedTab,
                    onTabSelected = onTabSelected,
                )
            }
        },
    ) { paddingValues ->
        // 底栏实测高度已包含系统安全区。列表末尾留出这段空间，页面仍铺到底栏下方供玻璃效果采样。
        val bottomPadding = scaffoldBottomPadding(
            paddingValues,
            bottomExtra = if (floatingBottomBarEnabled) ContentBreathingRoom else 0.dp,
        )
        SideEffect { onBottomPaddingChange(bottomPadding) }
        CompositionLocalProvider(
            LocalScaffoldIncludesBottomPadding provides false,
            LocalLibraryBottomContentPadding provides bottomPadding,
        ) {
            val modifier = Modifier.fillMaxSize()
            content(if (backdrop != null) modifier.layerBackdrop(backdrop) else modifier)
        }
    }
}
