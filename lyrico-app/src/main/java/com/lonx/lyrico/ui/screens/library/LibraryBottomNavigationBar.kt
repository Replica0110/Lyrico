package com.lonx.lyrico.ui.screens.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.data.settings.MiuixFloatingBarEffect
import com.lonx.lyrico.ui.components.effect.LocalUiAppearance
import top.yukonga.miuix.kmp.basic.FloatingNavigationBar
import top.yukonga.miuix.kmp.basic.FloatingNavigationBarItem
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem


@Composable
internal fun LibraryBottomNavigationBar(
    tabs: List<LibraryTab>,
    selectedTab: LibraryTab,
    onTabSelected: (LibraryTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    NavigationBar(modifier = modifier.fillMaxWidth()) {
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
    NavigationRail(
        modifier = modifier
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
internal fun LibraryBlurBottomBar(
    backdrop: LayerBackdrop?,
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
    // FloatingNavigationBar applies its modifier to an inner Row, so parent alignment
    // and size observation belong on our own root for both materials.
    Box(modifier = modifier) {
        if (LocalUiAppearance.current.miuixFloatingBar == MiuixFloatingBarEffect.GLASS && backdrop != null) {
            GlassNavigationBar(
                items = tabs.map { GlassNavigationItem(it.icon, label = stringResource(it.titleRes)) },
                selectedIndex = tabs.indexOf(selectedTab),
                onSelect = { onSelect(tabs[it]) },
                backdrop = backdrop,
            )
        } else {
            FloatingNavigationBar {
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
