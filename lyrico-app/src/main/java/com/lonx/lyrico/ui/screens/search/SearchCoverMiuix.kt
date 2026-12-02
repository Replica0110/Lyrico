package com.lonx.lyrico.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.lonx.lyrico.ui.components.effect.FloatingSearchSurfaceMiuix
import com.lonx.lyrico.ui.components.effect.LocalFloatingSearchSurfaceMiuix
import com.lonx.lyrico.ui.components.effect.floatingSearchSurfaceMiuix
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.image.PreviewableImage
import com.lonx.lyrico.ui.components.image.rememberTintedPainter
import com.lonx.lyrico.ui.theme.LyricoColors
import com.lonx.lyrico.ui.theme.isDarkTheme
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun SearchCoverActionsMiuix(onSubmit: () -> Unit) {
    val surface = checkNotNull(LocalFloatingSearchSurfaceMiuix.current)
    IconButton(
        onClick = onSubmit,
        modifier = Modifier.size(44.dp).floatingSearchSurfaceMiuix(surface),
        cornerRadius = 22.dp,
    ) {
        Icon(LucideIcons.Search, stringResource(R.string.action_search), tint = MiuixTheme.colorScheme.primary)
    }
}

@Composable
internal fun SearchCoverMiuixShell(
    title: String,
    scrollBehavior: PageScrollBehavior,
    onBack: () -> Unit,
    searchField: @Composable (Modifier) -> Unit,
    sourceTabs: @Composable () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    val backdrop = rememberMiuixTopBarBackdrop()
    val surface = remember(backdrop) { FloatingSearchSurfaceMiuix(backdrop?.miuix) }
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

@Composable
internal fun SearchCoverLoadingMiuix(size: Dp) {
    CircularProgressIndicator(size = size)
}

@Composable
internal fun SearchCoverPaginationFooterMiuix(action: SearchCoverPaginationAction) {
    val text = when (action) {
        is SearchCoverPaginationAction.LoadMore -> R.string.search_load_more
        is SearchCoverPaginationAction.LoadMoreError -> R.string.search_load_more_failed
    }
    val icon = if (action is SearchCoverPaginationAction.LoadMoreError) LucideIcons.RefreshCw else LucideIcons.Plus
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
internal fun SearchCoverLoadingMoreMiuix() {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(size = 20.dp)
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.search_loading_more),
            fontSize = 14.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
    }
}

@Composable
internal fun CoverGridItemMiuix(
    cover: CoverSearchResult,
    onClick: () -> Unit,
    onImageSizeLoaded: (String, Pair<Int, Int>) -> Unit
) {
    val imageSize by rememberArtworkDimensions(cover.url)
    val notifyImageSizeLoaded by androidx.compose.runtime.rememberUpdatedState(onImageSizeLoaded)
    LaunchedEffect(cover.url, imageSize) { imageSize?.let { notifyImageSizeLoaded(cover.url, it) } }
    Card(
        modifier = Modifier,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer)
    ) {
        Column(Modifier.clip(RoundedCornerShape(CardDefaults.CornerRadius)).clickable(onClick = onClick)) {
            Box(Modifier.fillMaxWidth().aspectRatio(1f).background(LyricoColors.coverPlaceholder)) {
                PreviewableImage(
                    model = cover.url,
                    onClick = onClick,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                    placeholder = rememberTintedPainter(
                        painterResource(R.drawable.ic_album_24dp), LyricoColors.coverPlaceholderIcon
                    ),
                    error = rememberTintedPainter(
                        painterResource(R.drawable.ic_album_24dp), LyricoColors.coverPlaceholderIcon
                    )
                )
                val textColor = if (isDarkTheme) Color.Black else Color.White
                Box(
                    Modifier.align(Alignment.TopStart).padding(4.dp)
                        .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = cover.source.labelRes?.let { stringResource(it) } ?: cover.source.name,
                        color = textColor, fontSize = 9.sp, fontWeight = FontWeight.Bold
                    )
                }
                imageSize?.let {
                    Box(
                        Modifier.align(Alignment.BottomEnd).padding(4.dp)
                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${it.first}×${it.second}", color = Color.White,
                            fontSize = 9.sp, fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(8.dp)) {
                Text(
                    text = cover.title.ifBlank { stringResource(R.string.unknown_title) },
                    style = MiuixTheme.textStyles.body2, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = cover.artist.ifBlank { stringResource(R.string.unknown_artist) },
                    style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = cover.album.ifBlank { stringResource(R.string.unknown_album) },
                    style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = cover.date.ifBlank { stringResource(R.string.unknown_year) },
                    style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
