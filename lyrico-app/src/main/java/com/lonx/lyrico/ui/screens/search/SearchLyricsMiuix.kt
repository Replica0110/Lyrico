package com.lonx.lyrico.ui.screens.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarContainer
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import com.lonx.lyrico.ui.components.bar.miuixTopBarSource
import com.lonx.lyrico.ui.components.bar.rememberMiuixTopBarBackdrop
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.effect.LocalFloatingSearchSurfaceMiuix
import com.lonx.lyrico.ui.components.effect.floatingSearchSurface
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.TopBarIcons
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun SearchLyricsMiuixShell(
    title: String,
    scrollBehavior: PageScrollBehavior,
    onBack: () -> Unit,
    onOpenLyricsSettings: (() -> Unit)?,
    searchField: @Composable (Modifier) -> Unit,
    sourceTabs: @Composable () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    val backdrop = rememberMiuixTopBarBackdrop()
    val surface = floatingSearchSurface(backdrop?.miuix, scrollBehavior)
    val searchControls: @Composable () -> Unit = {
        Column {
            CompositionLocalProvider(LocalFloatingSearchSurfaceMiuix provides surface) {
                searchField(Modifier.fillMaxWidth().padding(surface.inputPadding))
                sourceTabs()
            }
        }
    }
    Scaffold(
        topBar = {
            MiuixTopBarContainer(backdrop) {
                Column {
                    MiuixTopAppBar(
                        title = title,
                        scrollBehavior = scrollBehavior,
                        retainHeight = backdrop?.miuix == null,
                        bottomContent = { if (backdrop?.miuix != null) searchControls() },
                        navigationIcon = {
                            MiuixTopBarIconButton(onClick = onBack) {
                                Icon(TopBarIcons.ArrowLeft, stringResource(R.string.action_back))
                            }
                        },
                        actions = {
                            if (onOpenLyricsSettings != null) {
                                MiuixTopBarIconButton(onClick = onOpenLyricsSettings) {
                                    Icon(TopBarIcons.Settings, stringResource(R.string.search_settings))
                                }
                            }
                        },
                    )
                    if (backdrop?.miuix == null) searchControls()
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().miuixTopBarSource(backdrop)) { content(padding) }
    }
}

@Composable
internal fun SearchLyricsLoadingMiuix(size: Dp) {
    CircularProgressIndicator(size = size)
}

@Composable
internal fun SearchLyricsLoadingMoreMiuix() {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(size = 20.dp)
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.search_loading_more), fontSize = 14.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
    }
}

@Composable
internal fun SearchLyricsPaginationFooterMiuix(action: SearchLyricsPaginationAction) {
    val text = when (action) {
        is SearchLyricsPaginationAction.LoadMore -> R.string.search_load_more
        is SearchLyricsPaginationAction.LoadMoreError -> R.string.search_load_more_failed
    }
    val icon = if (action is SearchLyricsPaginationAction.LoadMoreError) LucideIcons.RefreshCw else LucideIcons.Plus
    val colors = PillButtonDefaults.plainColors()
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), Alignment.Center) {
        PillButton(
            text = stringResource(text),
            onClick = action.onClick,
            colors = colors,
            leading = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = colors.contentColor) },
        )
    }
}
