@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.search

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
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
import com.lonx.lyrico.ui.components.image.PreviewableImage
import com.lonx.lyrico.ui.components.image.rememberTintedPainter
import com.lonx.lyrico.ui.components.scaffold.scaffoldPageWindowInsets
import com.lonx.lyrico.ui.theme.LyricoColors
import com.lonx.lyrico.ui.theme.isDarkTheme
import com.moriafly.salt.ui.Button
import com.moriafly.salt.ui.ButtonAppearance
import com.moriafly.salt.ui.Card
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.gestures.cupertino.CupertinoOverscrollEffectFactory


@Composable
internal fun SearchCoverActionsSalt(onSubmit: () -> Unit) {
    Button(onClick = onSubmit, text = stringResource(R.string.action_search), appearance = ButtonAppearance.Plain)
}

@Composable
internal fun SearchCoverSaltShell(
    searchField: @Composable (Modifier) -> Unit,
    content: @Composable (Modifier) -> Unit
) {
    // Salt 该页没有标题栏：固定搜索行为首屏，其余内容按 Salt 主题滚动到状态栏之下。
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
internal fun SearchCoverLoadingSalt(size: Dp) {
    SaltCoverCircularProgress(size)
}

@Composable
internal fun SearchCoverPaginationFooterSalt(action: SearchCoverPaginationAction) {
    val text = when (action) {
        is SearchCoverPaginationAction.LoadMore -> R.string.search_load_more
        is SearchCoverPaginationAction.LoadMoreError -> R.string.search_load_more_failed
    }
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), Alignment.Center) {
        Button(onClick = action.onClick, text = stringResource(text), appearance = ButtonAppearance.Plain)
    }
}

@Composable
internal fun SearchCoverLoadingMoreSalt() {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SaltCoverCircularProgress(20.dp)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.search_loading_more), style = SaltTheme.textStyles.sub, color = SaltTheme.colors.subText)
    }
}

/** SaltUI 没有加载指示器，统一使用 Salt 配色的回退控件。 */
@Composable
private fun SaltCoverCircularProgress(size: Dp = 32.dp) {
    androidx.compose.material3.CircularProgressIndicator(
        modifier = Modifier.width(size).aspectRatio(1f),
        color = SaltTheme.colors.highlight,
        trackColor = SaltTheme.colors.stroke,
    )
}

@Composable
internal fun CoverGridItemSalt(
    cover: CoverSearchResult,
    onClick: () -> Unit,
    onImageSizeLoaded: (String, Pair<Int, Int>) -> Unit
) {
    val imageSize by rememberArtworkDimensions(cover.url)
    val notifyImageSizeLoaded by rememberUpdatedState(onImageSizeLoaded)
    LaunchedEffect(cover.url, imageSize) { imageSize?.let { notifyImageSizeLoaded(cover.url, it) } }
    Card(modifier = Modifier) {
        Column(Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)) {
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
                        .background(SaltTheme.colors.highlight.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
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
                    style = SaltTheme.textStyles.main, fontWeight = FontWeight.Medium, color = SaltTheme.colors.text,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = cover.artist.ifBlank { stringResource(R.string.unknown_artist) },
                    style = SaltTheme.textStyles.sub, color = SaltTheme.colors.subText,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = cover.album.ifBlank { stringResource(R.string.unknown_album) },
                    style = SaltTheme.textStyles.sub, color = SaltTheme.colors.subText,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = cover.date.ifBlank { stringResource(R.string.unknown_year) },
                    style = SaltTheme.textStyles.sub, color = SaltTheme.colors.subText,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
