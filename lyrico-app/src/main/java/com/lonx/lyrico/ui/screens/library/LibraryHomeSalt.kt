@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.library

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.SaltFloatingBarEffect
import com.lonx.lyrico.data.song.library.SortOrder
import com.lonx.lyrico.ui.components.bar.SaltSelectionActions
import com.lonx.lyrico.ui.components.bar.SelectionTopBarState
import com.lonx.lyrico.ui.components.bar.SelectionTopBarTransition
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.effect.LocalUiAppearance
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.library.ContentBreathingRoom
import com.lonx.lyrico.ui.components.library.LocalLibraryBottomContentPadding
import com.lonx.lyrico.ui.components.scaffold.LocalScaffoldIncludesBottomPadding
import com.lonx.lyrico.ui.components.scaffold.LocalScaffoldIncludesStartPadding
import com.lonx.lyrico.ui.components.scaffold.scaffoldPageWindowInsets
import com.moriafly.salt.ui.BottomBar
import com.moriafly.salt.ui.BottomBarItem
import com.moriafly.salt.ui.Icon
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.bar.FloatingBottomBar
import com.moriafly.salt.ui.bar.FloatingBottomBarItem
import com.moriafly.salt.ui.gestures.cupertino.CupertinoOverscrollEffectFactory
import com.moriafly.salt.ui.material.GlassEffect
import com.moriafly.salt.ui.material.glassSource
import com.moriafly.salt.ui.material.rememberGlassSource
import com.moriafly.salt.ui.popup.PopupActionMenu
import com.moriafly.salt.ui.popup.PopupMenuScope
import com.moriafly.salt.ui.popup.rememberPopupState
import com.lonx.lyrico.ui.components.scaffold.SaltScreen as BasicScreen


@Composable
internal fun SaltLibraryPage(
    title: String,
    subtitle: String = "",
    onSettings: () -> Unit,
    onSearch: () -> Unit,
    sortOrder: SortOrder,
    onSortOrderChange: (SortOrder) -> Unit,
    sortOptions: PopupMenuScope.() -> Unit,
    selection: SelectionTopBarState? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    BoxWithConstraints {
        val layoutDirection = LocalLayoutDirection.current
        val pagePadding = scaffoldPageWindowInsets().asPaddingValues()
        val availableWidth =
            maxWidth -
                pagePadding.calculateStartPadding(layoutDirection) -
                pagePadding.calculateEndPadding(layoutDirection)
        val compact = availableWidth < 360.dp
        // Native title-bar slots retain the app's selection animation without replacing Salt's
        // backdrop.
        BasicScreen(
            contentPadding = pagePadding,
            actionButton = {
                SelectionTopBarTransition(selection, Alignment.CenterStart) { selected ->
                    val leadingMaxWidth =
                        (availableWidth -
                                if (selected == null) 112.dp else if (compact) 128.dp else 188.dp)
                            .coerceAtLeast(40.dp)
                    Row(
                        Modifier.widthIn(max = leadingMaxWidth),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (selected == null) {
                            SaltIconButton(
                                LucideIcons.Settings,
                                stringResource(R.string.settings_title),
                                onSettings,
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Column(Modifier.weight(1f, fill = false)) {
                            Text(
                                selected?.title ?: title,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (selected == null && subtitle.isNotBlank()) {
                                Text(
                                    text = subtitle,
                                    style = SaltTheme.textStyles.sub,
                                    color = SaltTheme.colors.subText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            },
            toolButtons = {
                SelectionTopBarTransition(selection, Alignment.CenterEnd) { selected ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (selected != null) {
                            SaltSelectionActions(selected, compact)
                        } else {
                            SaltIconButton(
                                LucideIcons.Search,
                                stringResource(R.string.cd_search),
                                onSearch,
                            )
                            Box {
                                val popup = rememberPopupState()
                                SaltIconButton(
                                    icon = LucideIcons.Sort,
                                    label = stringResource(R.string.cd_sort),
                                    onClick = popup::expend,
                                )
                                PopupActionMenu(
                                    expanded = popup.expend,
                                    onDismissRequest = popup::dismiss,
                                ) {
                                    SortOrder.entries.forEach { direction ->
                                        radioItem(
                                            text = { Text(stringResource(direction.labelRes)) },
                                            selected = direction == sortOrder,
                                            onClick = { onSortOrderChange(direction) },
                                            closeOnClick = false,
                                        )
                                    }
                                    divider()
                                    sortOptions()
                                }
                            }
                        }
                    }
                }
            },
        ) { padding ->
            content(padding)
        }
    }
}

@Composable
internal fun LibraryHomeSalt(
    tabs: List<LibraryTab>,
    selectedTab: LibraryTab,
    rail: Boolean,
    floatingBottomBarEnabled: Boolean,
    onTabSelected: (LibraryTab) -> Unit,
    onBottomPaddingChange: (androidx.compose.ui.unit.Dp) -> Unit,
    content: @Composable () -> Unit,
) {
    val systemBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomBarColor = SaltTheme.colors.subBackground
        .compositeOver(SaltTheme.colors.background)
        .copy(alpha = 0.95f)
    val density = LocalDensity.current
    var floatingBarHeight by remember(density, systemBottom) {
        mutableStateOf(56.dp + 12.dp + systemBottom)
    }
    val bottomContentPadding = when {
        rail -> 0.dp
        floatingBottomBarEnabled -> floatingBarHeight + ContentBreathingRoom
        else -> 56.dp + systemBottom
    }
    SideEffect { onBottomPaddingChange(bottomContentPadding) }
    CompositionLocalProvider(
        LocalIndication provides SaltTheme.configs.indication,
        LocalOverscrollFactory provides CupertinoOverscrollEffectFactory(),
    ) {
        if (rail) {
            Row(Modifier.fillMaxSize().background(SaltTheme.colors.background)) {
                Column(
                    Modifier.windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Start)
                        )
                        .width(88.dp)
                        .fillMaxHeight()
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical)
                        ),
                    verticalArrangement = Arrangement.Center,
                ) {
                    tabs.forEach { tab ->
                        Column(
                            Modifier.fillMaxWidth()
                                .clickable(role = Role.Tab, onClick = { onTabSelected(tab) })
                                .padding(vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            val color =
                                if (tab == selectedTab) SaltTheme.colors.highlight
                                else SaltTheme.colors.subText
                            Icon(rememberVectorPainter(tab.icon), null, tint = color)
                            Text(
                                stringResource(tab.titleRes),
                                color = color,
                                style = SaltTheme.textStyles.sub,
                            )
                        }
                    }
                }
                Box(Modifier.weight(1f)) {
                    CompositionLocalProvider(
                        LocalScaffoldIncludesStartPadding provides false,
                        LocalScaffoldIncludesBottomPadding provides true,
                        LocalLibraryBottomContentPadding provides 0.dp,
                        content = content,
                    )
                }
            }
        } else if (floatingBottomBarEnabled) {
            val source = rememberGlassSource()
            val surfaceEffect = when (LocalUiAppearance.current.saltFloatingBar) {
                SaltFloatingBarEffect.SOLID -> GlassEffect.Solid(
                    lightColor = bottomBarColor,
                    darkColor = bottomBarColor,
                )
                SaltFloatingBarEffect.BLUR -> GlassEffect.Blur
                SaltFloatingBarEffect.REGULAR -> GlassEffect.Regular()
                SaltFloatingBarEffect.TRANSPARENT -> GlassEffect.Transparent
            }
            val needsSource = surfaceEffect !is GlassEffect.Solid
            Box(Modifier.fillMaxSize().background(SaltTheme.colors.background)) {
                Box(
                    Modifier.fillMaxSize().then(
                        if (needsSource) Modifier.glassSource(source) else Modifier
                    )
                ) {
                    CompositionLocalProvider(
                        LocalScaffoldIncludesBottomPadding provides false,
                        LocalLibraryBottomContentPadding provides bottomContentPadding,
                        content = content,
                    )
                }
                FloatingBottomBar(
                    modifier = Modifier.align(Alignment.BottomCenter)
                        .onSizeChanged { floatingBarHeight = with(density) { it.height.toDp() } }
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                        )
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    glassSource = source,
                    glassEffect = surfaceEffect,
                ) {
                    tabs.forEach { tab ->
                        FloatingBottomBarItem(
                            selected = tab == selectedTab,
                            onClick = { onTabSelected(tab) },
                            icon = { Icon(rememberVectorPainter(tab.icon), null) },
                            label = { Text(stringResource(tab.titleRes)) },
                        )
                    }
                }
            }
        } else {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(SaltTheme.colors.background)) {
                    CompositionLocalProvider(
                        LocalScaffoldIncludesBottomPadding provides false,
                        LocalLibraryBottomContentPadding provides bottomContentPadding,
                        content = content,
                    )
                }
                BottomBar(
                    modifier = Modifier.align(Alignment.BottomCenter)
                        .background(bottomBarColor)
                        .navigationBarsPadding(),
                    backgroundColor = Color.Transparent,
                ) {
                    tabs.forEach { tab ->
                        BottomBarItem(
                            state = tab == selectedTab,
                            onClick = { onTabSelected(tab) },
                            painter = rememberVectorPainter(tab.icon),
                            text = stringResource(tab.titleRes),
                        )
                    }
                }
            }
        }
    }
}
