package com.lonx.lyrico.ui.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.bar.miuixBarBlur
import com.lonx.lyrico.ui.components.icons.GlassIcons
import top.yukonga.miuix.kmp.basic.FloatingNavigationBar
import top.yukonga.miuix.kmp.basic.FloatingNavigationBarItem
import top.yukonga.miuix.kmp.basic.FloatingToolbarDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.NavigationRailValue
import top.yukonga.miuix.kmp.basic.rememberNavigationRailState
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.material.EdgeStrokes
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.edgeStroke
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun LibraryBottomNavigationBar(
    tabs: List<LibraryTab>,
    selectedTab: LibraryTab,
    onTabSelected: (LibraryTab) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: LayerBackdrop? = null,
) {
    val haptic = LocalHapticFeedback.current
    val surface = MiuixTheme.colorScheme.surface
    val blur = if (backdrop != null) Modifier.miuixBarBlur(backdrop, surface.copy(alpha = 0.8f)) else Modifier
    NavigationBar(
        modifier = modifier.fillMaxWidth().then(blur),
        color = if (backdrop != null) Color.Transparent else surface,
    ) {
        tabs.forEach { tab ->
            NavigationBarItem(
                selected = tab == selectedTab,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onTabSelected(tab)
                },
                icon = tab.icon,
                label = stringResource(tab.titleRes),
            )
        }
    }
}

@Composable
fun LibraryNavigationRail(
    tabs: List<LibraryTab>,
    selectedTab: LibraryTab,
    onTabSelected: (LibraryTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val expanded = LocalWindowInfo.current.containerDpSize.width >= 1200.dp
    val state = rememberNavigationRailState(
        initialValue = if (expanded) NavigationRailValue.Expanded else NavigationRailValue.Collapsed,
    )
    LaunchedEffect(expanded) {
        if (expanded) state.expand() else state.collapse()
    }
    val insets = WindowInsets.systemBars.union(WindowInsets.captionBar).union(WindowInsets.displayCutout)
    NavigationRail(
        modifier = modifier.background(MiuixTheme.colorScheme.surface)
            .windowInsetsPadding(insets.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)),
        defaultWindowInsetsPadding = false,
        state = state,
    ) {
        tabs.forEach { tab ->
            NavigationRailItem(
                selected = tab == selectedTab,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onTabSelected(tab)
                },
                icon = tab.icon,
                label = stringResource(tab.titleRes)
            )
        }
    }
}

/** Floating navigation uses Miuix's own layout, gestures and material. */
@Composable
internal fun LibraryFloatingNavigationBar(
    backdrop: LayerBackdrop?,
    glass: Boolean,
    onSearch: () -> Unit,
    tabs: List<LibraryTab>,
    selectedTab: LibraryTab,
    onTabSelected: (LibraryTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val onSelect: (LibraryTab) -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onTabSelected(it)
    }
    // FloatingNavigationBar 的 modifier 作用于内部 Row，外边距统一放在两种底栏的外层。
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        if (glass && backdrop != null) {
            GlassNavigationBar(
                items = tabs.map { GlassNavigationItem(it.icon, label = stringResource(it.titleRes)) },
                selectedIndex = tabs.indexOf(selectedTab),
                onSelect = { onSelect(tabs[it]) },
                backdrop = backdrop,
                modifier = Modifier.glassNavigationWidth(tabs.size),
                trailingAction = {
                    GlassIconButton(
                        onClick = onSearch,
                        backdrop = backdrop,
                        size = GlassNavigationBarDefaults.Height,
                        shadow = GlassShadows.Float,
                    ) {
                        Icon(
                            imageVector = GlassIcons.Search,
                            contentDescription = stringResource(R.string.cd_search),
                            modifier = Modifier.size(28.dp),
                            tint = MiuixTheme.colorScheme.onSurface,
                        )
                    }
                },
            )
        } else {
            val surface = MiuixTheme.colorScheme.surfaceContainer
            val shape = RoundedCornerShape(FloatingToolbarDefaults.CornerRadius)
            val blur = if (backdrop != null) {
                val stroke = if (MiuixTheme.colorScheme.background.luminance() < 0.5f) EdgeStrokes.MiddleDark else EdgeStrokes.MiddleLight
                Modifier.miuixBarBlur(backdrop, surface.copy(alpha = 0.6f), shape).edgeStroke(shape, stroke)
            } else Modifier
            FloatingNavigationBar(
                modifier = blur,
                color = if (backdrop != null) Color.Transparent else surface,
            ) {
                tabs.forEach { tab ->
                    FloatingNavigationBarItem(
                        selected = tab == selectedTab,
                        onClick = { onSelect(tab) },
                        icon = tab.icon,
                        label = stringResource(tab.titleRes),
                    )
                }
            }
        }
    }
}

// Width policy from compose-miuix-ui/miuix GlassPage (0.9.5-rc06, Apache-2.0).
private fun Modifier.glassNavigationWidth(tabCount: Int) = layout { measurable, constraints ->
    val actionWidth = (GlassNavigationBarDefaults.Height + GlassNavigationBarDefaults.ActionSpacing).roundToPx()
    val available = constraints.maxWidth - actionWidth + (10.dp * (tabCount - 1) - 6.dp).roundToPx()
    val width = if (constraints.hasBoundedWidth && available > 400.dp.roundToPx()) {
        constraints.constrainWidth(344.dp.roundToPx() + actionWidth)
    } else {
        constraints.maxWidth
    }
    val bar = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(bar.width, bar.height) { bar.placeRelative(0, 0) }
}
