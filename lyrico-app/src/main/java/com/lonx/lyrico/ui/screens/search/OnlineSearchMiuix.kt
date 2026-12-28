package com.lonx.lyrico.ui.screens.search

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarContainer
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import com.lonx.lyrico.ui.components.bar.miuixTopBarSource
import com.lonx.lyrico.ui.components.bar.rememberMiuixTopBarBackdrop
import com.lonx.lyrico.ui.components.effect.FloatingSearchSurfaceMiuix
import com.lonx.lyrico.ui.components.effect.LocalFloatingSearchSurfaceMiuix
import com.lonx.lyrico.ui.components.effect.floatingSearchSurfaceMiuix
import com.lonx.lyrico.ui.components.icons.LucideIcons
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun SearchSubmitButtonMiuix(onSubmit: () -> Unit) {
    val surface = checkNotNull(LocalFloatingSearchSurfaceMiuix.current)
    val icon: @Composable () -> Unit = {
        Icon(LucideIcons.Search, stringResource(R.string.action_search), tint = MiuixTheme.colorScheme.primary)
    }
    if (surface.backdrop != null) {
        GlassIconButton(onClick = onSubmit, backdrop = surface.backdrop, content = icon)
    } else {
        IconButton(
            onClick = onSubmit,
            modifier = Modifier.size(44.dp).floatingSearchSurfaceMiuix(surface),
            cornerRadius = 22.dp,
            content = icon,
        )
    }
}

@Composable
internal fun OnlineSearchMiuix(
    title: String,
    scrollBehavior: PageScrollBehavior,
    onBack: () -> Unit,
    onOpenLyricsSettings: (() -> Unit)? = null,
    searchField: @Composable (Modifier) -> Unit,
    sourceTabs: @Composable () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    val backdrop = rememberMiuixTopBarBackdrop(enabled = true)
    val surface = remember(backdrop, scrollBehavior) { FloatingSearchSurfaceMiuix(backdrop?.miuix, scrollBehavior) }
    Scaffold(
        topBar = {
            MiuixTopBarContainer(backdrop) {
                Column {
                    MiuixTopAppBar(
                        title = title,
                        scrollBehavior = scrollBehavior,
                        navigationIcon = {
                            MiuixTopBarIconButton(onClick = onBack) {
                                Icon(LucideIcons.ArrowLeft, stringResource(R.string.action_back))
                            }
                        },
                        actions = {
                            if (onOpenLyricsSettings != null) {
                                MiuixTopBarIconButton(onClick = onOpenLyricsSettings) {
                                    Icon(LucideIcons.Settings, stringResource(R.string.search_settings))
                                }
                            }
                        },
                    )
                    CompositionLocalProvider(LocalFloatingSearchSurfaceMiuix provides surface) {
                        searchField(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp))
                        sourceTabs()
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().miuixTopBarSource(backdrop)) { content(padding) }
    }
}
