package com.lonx.lyrico.ui.screens.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.song.search.SongSearchResult
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.card.MiuixListCard
import com.lonx.lyrico.ui.components.icons.LucideIcons
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun SearchResultsLoadingMiuix(size: Dp) {
    CircularProgressIndicator(size = size)
}

@Composable
internal fun SearchResultsPaginationFooterMiuix(action: SearchPaginationAction) {
    val text = when (action) {
        is SearchPaginationAction.LoadMore -> R.string.search_load_more
        is SearchPaginationAction.LoadMoreError -> R.string.search_load_more_failed
    }
    val icon = if (action is SearchPaginationAction.LoadMoreError) LucideIcons.RefreshCw else LucideIcons.Plus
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

@Composable
internal fun SearchResultItemMiuix(
    song: SongSearchResult,
    showCover: Boolean,
    onClick: () -> Unit
) {
    MiuixListCard(
        modifier = Modifier.padding(bottom = 6.dp)
            .clip(RoundedCornerShape(CardDefaults.CornerRadius))
            .clickable(onClick = onClick)
    ) {
        SearchResultContent(
            song = song,
            showCover = showCover,
            onClick = onClick,
            titleStyle = MiuixTheme.textStyles.body1.copy(
                color = MiuixTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold,
            ),
            detailStyle = MiuixTheme.textStyles.footnote2.copy(
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = 12.sp,
            ),
            accent = MiuixTheme.colorScheme.primary,
        )
    }
}
