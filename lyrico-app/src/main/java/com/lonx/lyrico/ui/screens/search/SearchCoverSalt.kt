@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.search

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.lonx.lyrico.ui.components.image.PreviewableImage
import com.lonx.lyrico.ui.components.image.rememberTintedPainter
import com.lonx.lyrico.ui.components.message.messageTopBar
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.theme.LyricoColors
import com.lonx.lyrico.ui.theme.isDarkTheme
import com.moriafly.salt.ui.Card
import com.moriafly.salt.ui.Icon
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.material.GlassEffect
import com.moriafly.salt.ui.material.glassSource
import com.moriafly.salt.ui.material.rememberGlassSource

@Composable
internal fun SearchCoverActionsSalt(onSubmit: () -> Unit) {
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
internal fun SearchCoverSaltShell(
    title: String,
    onBack: () -> Unit,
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
internal fun SearchCoverLoadingSalt(size: Dp) {
    SaltCoverCircularProgress(size)
}

@Composable
internal fun SearchCoverPaginationFooterSalt(action: SearchCoverPaginationAction) {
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
            leading = { Icon(rememberVectorPainter(icon), contentDescription = null, modifier = Modifier.size(18.dp), tint = colors.contentColor) },
        )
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
