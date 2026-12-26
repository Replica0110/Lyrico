@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.search

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.SaltTopBarEffect
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.effect.FloatingSearchSurfaceSalt
import com.lonx.lyrico.ui.components.effect.LocalFloatingSearchSurfaceSalt
import com.lonx.lyrico.ui.components.effect.LocalUiAppearance
import com.lonx.lyrico.ui.components.effect.floatingSearchSurfaceSalt
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.message.messageTopBar
import com.lonx.lyrico.ui.components.progress.SaltCircularProgressIndicator
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.moriafly.salt.ui.Icon
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.material.GlassEffect
import com.moriafly.salt.ui.material.glassSource
import com.moriafly.salt.ui.material.rememberGlassSource

@Composable
internal fun SearchLyricsActionsSalt(onSubmit: () -> Unit) {
    val surface = checkNotNull(LocalFloatingSearchSurfaceSalt.current)
    Box(Modifier.floatingSearchSurfaceSalt(surface)) {
        SaltIconButton(
            icon = LucideIcons.Search,
            label = stringResource(R.string.action_search),
            onClick = onSubmit,
            size = 44.dp,
            tint = SaltTheme.colors.highlight,
        )
    }
}

@Composable
internal fun SearchLyricsSaltShell(
    title: String,
    onBack: () -> Unit,
    onOpenLyricsSettings: (() -> Unit)?,
    searchField: @Composable (Modifier) -> Unit,
    sourceTabs: @Composable () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    val source = rememberGlassSource()
    val effect = if (LocalUiAppearance.current.saltTopBar != SaltTopBarEffect.NONE &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    ) GlassEffect.Blur else null
    val surface = remember(source, effect) { FloatingSearchSurfaceSalt(source, effect) }
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    var controlsHeight by remember { mutableIntStateOf(0) }
    PageScaffold(
        title = title,
        onBack = onBack,
        actions = {
            if (onOpenLyricsSettings != null) {
                SaltIconButton(LucideIcons.Settings, stringResource(R.string.search_settings), onOpenLyricsSettings)
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier.fillMaxSize()
                    .then(if (effect != null) Modifier.glassSource(source) else Modifier)
                    .background(SaltTheme.colors.background),
            ) {
                content(
                    PaddingValues(
                        start = padding.calculateStartPadding(direction),
                        top = padding.calculateTopPadding() + with(density) { controlsHeight.toDp() },
                        end = padding.calculateEndPadding(direction),
                        bottom = padding.calculateBottomPadding(),
                    ),
                )
            }
            CompositionLocalProvider(LocalFloatingSearchSurfaceSalt provides surface) {
                Column(
                    Modifier.fillMaxWidth().messageTopBar().padding(
                        start = padding.calculateStartPadding(direction),
                        top = padding.calculateTopPadding(),
                        end = padding.calculateEndPadding(direction),
                    ).onSizeChanged { controlsHeight = it.height },
                ) {
                    searchField(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp))
                    sourceTabs()
                }
            }
        }
    }
}

@Composable
internal fun SearchLyricsLoadingSalt(size: Dp) {
    SaltCircularProgressIndicator(size = size)
}

@Composable
internal fun SearchLyricsLoadingMoreSalt() {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SaltCircularProgressIndicator(size = 20.dp)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.search_loading_more), style = SaltTheme.textStyles.sub, color = SaltTheme.colors.subText)
    }
}

@Composable
internal fun SearchLyricsPaginationFooterSalt(action: SearchLyricsPaginationAction) {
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
            leading = { Icon(rememberVectorPainter(icon), contentDescription = null, modifier = Modifier.size(18.dp), tint = colors.contentColor) },
        )
    }
}
