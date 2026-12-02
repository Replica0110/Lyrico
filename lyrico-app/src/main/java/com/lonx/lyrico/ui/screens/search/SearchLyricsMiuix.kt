package com.lonx.lyrico.ui.screens.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.progress.SaltCircularProgressIndicator
import com.lonx.lyrico.ui.components.scaffold.scaffoldTopAppBarInsetsPadding
import com.lonx.lyrico.ui.components.scaffold.scaffoldTopHorizontalPadding
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun SearchLyricsActionsMiuix(onSubmit: () -> Unit, onOpenSettings: () -> Unit) {
    TextButton(onClick = onSubmit) {
        Text(stringResource(R.string.action_search), style = MiuixTheme.textStyles.main, color = MiuixTheme.colorScheme.primary)
    }
    IconButton(onClick = onOpenSettings) {
        Icon(LucideIcons.Settings, stringResource(R.string.search_settings), tint = MiuixTheme.colorScheme.primary)
    }
}

@Composable
internal fun SearchLyricsMiuixShell(
    searchField: @Composable (Modifier) -> Unit,
    content: @Composable (Modifier) -> Unit
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            Column(Modifier.scaffoldTopAppBarInsetsPadding().padding(vertical = 8.dp)) {
                searchField(Modifier.padding(horizontal = 12.dp))
            }
        }
    ) { paddingValues ->
        content(Modifier.fillMaxSize().padding(scaffoldTopHorizontalPadding(paddingValues)))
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
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), Alignment.Center) {
        MiuixTextButton(
            text = stringResource(text), onClick = action.onClick,
            colors = ButtonDefaults.textButtonColorsPrimary()
        )
    }
}
