package com.lonx.lyrico.ui.screens.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import com.lonx.lyrico.data.settings.MiuixFloatingBarEffect
import com.lonx.lyrico.ui.components.bar.rememberMiuixBarBackdrop
import com.lonx.lyrico.ui.components.effect.LocalUiAppearance
import com.lonx.lyrico.ui.components.library.ContentBreathingRoom
import com.lonx.lyrico.ui.components.library.LocalLibraryBottomContentPadding
import com.lonx.lyrico.ui.components.scaffold.LocalScaffoldIncludesBottomPadding
import com.lonx.lyrico.ui.components.scaffold.LocalScaffoldIncludesStartPadding
import com.lonx.lyrico.ui.components.scaffold.scaffoldBottomPadding
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRail
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationRailState
import top.yukonga.miuix.kmp.theme.MiuixTheme


internal val LocalLibraryBottomSearch = staticCompositionLocalOf { false }
internal val LocalLibraryRail = staticCompositionLocalOf<GlassNavigationRailState?> { null }

@Composable
internal fun LibraryHomeMiuix(
    glassRail: GlassNavigationRailState?,
    selecting: Boolean,
    tabs: List<LibraryTab>,
    selectedTab: LibraryTab,
    useNavigationRail: Boolean,
    floatingBottomBarEnabled: Boolean,
    onTabSelected: (LibraryTab) -> Unit,
    onSearch: () -> Unit,
    onBottomPaddingChange: (Dp) -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    val glassNavigation = floatingBottomBarEnabled &&
        LocalUiAppearance.current.miuixFloatingBar == MiuixFloatingBarEffect.GLASS
    if (glassRail != null) {
        val state = glassRail
        val backdrop = rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
        val haptic = LocalHapticFeedback.current
        SideEffect { onBottomPaddingChange(0.dp) }
        Box(Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalLibraryBottomContentPadding provides 0.dp, LocalLibraryRail provides state) {
                content(
                    Modifier.fillMaxSize().layerBackdrop(backdrop).layout { measurable, constraints ->
                        val progress = state.progress
                        val start = ((GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth) *
                            progress).roundToPx()
                        // Selection uses text actions across the full header, unlike the normal icon slots.
                        val top = if (selecting) {
                            val capsule = GlassNavigationRailDefaults.CollapsedTop + GlassNavigationRailDefaults.CollapsedHeight
                            ((capsule + 4.dp) * (1f - progress)).roundToPx()
                        } else 0
                        val page = measurable.measure(constraints.offset(-start, -top))
                        layout(constraints.maxWidth, constraints.maxHeight) { page.placeRelative(start, top) }
                    },
                )
            }
            GlassNavigationRail(
                items = tabs.map { GlassNavigationItem(it.icon, label = stringResource(it.titleRes)) },
                selectedIndex = tabs.indexOf(selectedTab),
                onSelect = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onTabSelected(tabs[it])
                },
                state = state,
                backdrop = backdrop,
            )
        }
        return
    }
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

    val backdrop = rememberMiuixBarBackdrop()
    Scaffold(
        bottomBar = {
            if (floatingBottomBarEnabled) {
                LibraryFloatingNavigationBar(
                    backdrop = backdrop,
                    glass = glassNavigation,
                    tabs = tabs,
                    selectedTab = selectedTab,
                    onTabSelected = onTabSelected,
                    onSearch = onSearch,
                    modifier = if (glassNavigation) Modifier.padding(horizontal = 24.dp) else Modifier,
                )
            } else {
                LibraryBottomNavigationBar(
                    backdrop = backdrop,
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
            LocalLibraryBottomSearch provides glassNavigation,
        ) {
            val modifier = Modifier.fillMaxSize()
            content(if (backdrop != null) modifier.layerBackdrop(backdrop) else modifier)
        }
    }
}
