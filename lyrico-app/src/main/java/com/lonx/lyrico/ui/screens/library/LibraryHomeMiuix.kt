package com.lonx.lyrico.ui.screens.library

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import com.lonx.lyrico.R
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
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRail
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.rememberGlassNavigationRailState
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
    val backdrop = if (floatingBottomBarEnabled && LocalUiAppearance.current.miuixFloatingBar == MiuixFloatingBarEffect.GLASS) {
        rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
    } else {
        null
    }
    if (useNavigationRail && backdrop != null) {
        SideEffect { onBottomPaddingChange(0.dp) }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val state = rememberGlassNavigationRailState(initialExpanded = maxWidth >= 840.dp)
            val haptic = LocalHapticFeedback.current
            val railWidth = minOf(GlassNavigationRailDefaults.ExpandedWidth, maxWidth * 0.36f)
            CompositionLocalProvider(LocalLibraryBottomContentPadding provides 0.dp) {
                // 展开时给侧栏留宽，收起时在顶栏上方留出胶囊位置，避免遮住搜索、排序和多选操作。
                content(
                    Modifier.fillMaxSize().layerBackdrop(backdrop).layout { measurable, constraints ->
                        val progress = state.progress.coerceIn(0f, 1f)
                        val start = ((GlassNavigationRailDefaults.Margin + railWidth) * progress).roundToPx()
                        val capsuleHeight = GlassNavigationRailDefaults.CollapsedTop + GlassNavigationRailDefaults.CollapsedHeight
                        val top = ((capsuleHeight + 4.dp) * (1f - progress)).roundToPx()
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
                expandedWidth = railWidth,
                expandContentDescription = stringResource(R.string.expand_navigation_rail),
                collapseContentDescription = stringResource(R.string.collapse_navigation_rail),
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
