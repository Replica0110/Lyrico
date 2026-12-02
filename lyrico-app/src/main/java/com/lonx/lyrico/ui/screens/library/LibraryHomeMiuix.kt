package com.lonx.lyrico.ui.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.settings.MiuixFloatingBarEffect
import com.lonx.lyrico.ui.components.effect.LocalUiAppearance
import com.lonx.lyrico.ui.components.library.*
import com.lonx.lyrico.ui.components.library.ContentBreathingRoom
import com.lonx.lyrico.ui.components.library.LocalLibraryBottomContentPadding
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
    val effect = LocalUiAppearance.current.miuixFloatingBar
    val floatingBackdrop = rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
        .takeIf { effect == MiuixFloatingBarEffect.GLASS }
    val systemBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val density = LocalDensity.current
    var floatingBarHeight by remember(density, systemBottom) {
        mutableStateOf(54.dp + 32.dp + systemBottom)
    }
    val floatingContentPadding = floatingBarHeight + ContentBreathingRoom
    Box(Modifier.fillMaxSize()) {
        if (useNavigationRail) {
            SideEffect {
                onBottomPaddingChange(0.dp)
            }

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
        } else if (floatingBottomBarEnabled) {
            SideEffect {
                onBottomPaddingChange(floatingContentPadding)
            }

            Box(
                modifier = Modifier.fillMaxSize()
                    .background(MiuixTheme.colorScheme.surface)
                    .then(if (floatingBackdrop != null) Modifier.layerBackdrop(floatingBackdrop) else Modifier),
            ) {
                CompositionLocalProvider(
                    LocalLibraryBottomContentPadding provides floatingContentPadding,
                ) {
                    content(Modifier.fillMaxSize())
                }
            }

            LibraryBlurBottomBar(
                modifier = Modifier.align(Alignment.BottomCenter)
                    .onSizeChanged { floatingBarHeight = with(density) { it.height.toDp() } }
                    .padding(horizontal = 16.dp),
                backdrop = floatingBackdrop,
                tabs = tabs,
                selectedTab = selectedTab,
                onTabSelected = onTabSelected,
            )
        } else {
            Scaffold(
                bottomBar = {
                    LibraryBottomNavigationBar(
                        tabs = tabs,
                        selectedTab = selectedTab,
                        onTabSelected = onTabSelected,
                    )
                }
            ) { paddingValues ->
                SideEffect {
                    onBottomPaddingChange(scaffoldBottomPadding(paddingValues))
                }

                val layoutDirection = LocalLayoutDirection.current
                Box(modifier = Modifier.fillMaxSize()) {
                    CompositionLocalProvider(
                        // The pager stays behind the bar so the backdrop can sample it;
                        // lists reserve this same space at their end instead.
                        LocalLibraryBottomContentPadding provides
                            scaffoldBottomPadding(paddingValues),
                    ) {
                        content(
                            Modifier.fillMaxSize()
                                .padding(
                                    start = paddingValues.calculateStartPadding(layoutDirection),
                                    end = paddingValues.calculateEndPadding(layoutDirection),
                                )
                        )
                    }
                }
            }
        }
    }
}
