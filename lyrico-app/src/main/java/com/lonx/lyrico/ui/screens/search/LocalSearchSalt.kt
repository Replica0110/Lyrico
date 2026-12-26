@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.search

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.SaltTopBarEffect
import com.lonx.lyrico.ui.components.bar.SearchBar
import com.lonx.lyrico.ui.components.bar.SelectionTopBarState
import com.lonx.lyrico.ui.components.effect.FloatingSearchSurfaceSalt
import com.lonx.lyrico.ui.components.effect.LocalFloatingSearchSurfaceSalt
import com.lonx.lyrico.ui.components.effect.LocalUiAppearance
import com.lonx.lyrico.ui.components.message.messageTopBar
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.material.GlassEffect
import com.moriafly.salt.ui.material.glassSource
import com.moriafly.salt.ui.material.rememberGlassSource

@Composable
internal fun LocalSearchSaltShell(
    title: String,
    selection: SelectionTopBarState?,
    onBack: () -> Unit,
    isSelectionMode: Boolean,
    searchState: TextFieldState,
    onSearch: (String) -> Unit,
    searchTabs: List<LocalSearchTab>,
    tabsReady: Boolean,
    pagerState: PagerState,
    onTabSelected: (Int) -> Unit,
    pages: @Composable (PaddingValues) -> Unit,
) {
    val source = rememberGlassSource()
    val topBarEffect = LocalUiAppearance.current.saltTopBar
    val effect = when {
        topBarEffect == SaltTopBarEffect.NONE -> null
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> GlassEffect.Blur
        else -> null
    }
    val surface = remember(source, effect) { FloatingSearchSurfaceSalt(source, effect) }
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    var controlsHeight by remember { mutableIntStateOf(0) }
    PageScaffold(title = title, onBack = onBack, selection = selection) { padding ->
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier.fillMaxSize()
                    .then(if (effect != null) Modifier.glassSource(source) else Modifier)
                    .background(SaltTheme.colors.background),
            ) {
                pages(
                    PaddingValues(
                        start = padding.calculateStartPadding(direction),
                        top = padding.calculateTopPadding() +
                            if (isSelectionMode) 0.dp else with(density) { controlsHeight.toDp() },
                        end = padding.calculateEndPadding(direction),
                        bottom = padding.calculateBottomPadding(),
                    ),
                )
            }
            if (!isSelectionMode) {
                CompositionLocalProvider(LocalFloatingSearchSurfaceSalt provides surface) {
                    Column(
                        Modifier.fillMaxWidth().messageTopBar().padding(
                            start = padding.calculateStartPadding(direction),
                            top = padding.calculateTopPadding(),
                            end = padding.calculateEndPadding(direction),
                        ).onSizeChanged { controlsHeight = it.height },
                    ) {
                        SearchBar(
                            state = searchState,
                            placeholder = stringResource(R.string.local_search_hint),
                            onSearch = onSearch,
                            autoFocus = true,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                        LocalSearchPillTabRow(
                            tabs = searchTabs,
                            ready = tabsReady,
                            selectedTabIndex = pagerState.targetPage,
                            onTabSelected = onTabSelected,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
