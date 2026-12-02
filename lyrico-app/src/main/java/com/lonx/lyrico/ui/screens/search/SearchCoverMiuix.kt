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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.image.PreviewableImage
import com.lonx.lyrico.ui.components.image.rememberTintedPainter
import com.lonx.lyrico.ui.components.scaffold.scaffoldTopAppBarInsetsPadding
import com.lonx.lyrico.ui.components.scaffold.scaffoldTopHorizontalPadding
import com.lonx.lyrico.ui.theme.LyricoColors
import com.lonx.lyrico.ui.theme.isDarkTheme
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun SearchCoverActionsMiuix(onSubmit: () -> Unit) {
    TextButton(onClick = onSubmit) {
        Text(stringResource(R.string.action_search), style = MiuixTheme.textStyles.main, color = MiuixTheme.colorScheme.primary)
    }
}

@Composable
internal fun SearchCoverMiuixShell(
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
internal fun SearchCoverLoadingMiuix(size: Dp) {
    CircularProgressIndicator(size = size)
}

@Composable
internal fun SearchCoverPaginationFooterMiuix(action: SearchCoverPaginationAction) {
    val text = when (action) {
        is SearchCoverPaginationAction.LoadMore -> R.string.search_load_more
        is SearchCoverPaginationAction.LoadMoreError -> R.string.search_load_more_failed
    }
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), Alignment.Center) {
        MiuixTextButton(
            text = stringResource(text),
            onClick = action.onClick,
            colors = ButtonDefaults.textButtonColorsPrimary()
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
