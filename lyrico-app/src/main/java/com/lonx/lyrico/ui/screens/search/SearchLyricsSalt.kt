@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.search

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.progress.SaltCircularProgressIndicator
import com.lonx.lyrico.ui.components.scaffold.scaffoldPageWindowInsets
import com.moriafly.salt.ui.Button
import com.moriafly.salt.ui.ButtonAppearance
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.gestures.cupertino.CupertinoOverscrollEffectFactory


@Composable
internal fun SearchLyricsActionsSalt(onSubmit: () -> Unit, onOpenSettings: () -> Unit) {
    Button(onClick = onSubmit, text = stringResource(R.string.action_search), appearance = ButtonAppearance.Plain)
    SaltIconButton(icon = LucideIcons.Settings, label = stringResource(R.string.search_settings), onClick = onOpenSettings)
}

@Composable
internal fun SearchLyricsSaltShell(
    searchField: @Composable (Modifier) -> Unit,
    content: @Composable (Modifier) -> Unit
) {
    // Salt 该页没有标题栏：固定搜索行为首屏。
    CompositionLocalProvider(
        LocalIndication provides SaltTheme.configs.indication,
        LocalOverscrollFactory provides CupertinoOverscrollEffectFactory(),
    ) {
        Column(
            Modifier.fillMaxSize().background(SaltTheme.colors.background)
                .windowInsetsPadding(scaffoldPageWindowInsets().only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
        ) {
            Column(
                Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                    .padding(vertical = 8.dp)
            ) {
                searchField(Modifier.padding(horizontal = 12.dp))
            }
            content(Modifier.fillMaxSize())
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
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), Alignment.Center) {
        Button(onClick = action.onClick, text = stringResource(text), appearance = ButtonAppearance.Plain)
    }
}
