package com.lonx.lyrico.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.lonx.lyrico.data.song.search.SongSearchResult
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
internal fun SearchResultsActionsMiuix(onSubmit: () -> Unit) {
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
internal fun SearchResultsMiuixShell(
    title: String,
    scrollBehavior: PageScrollBehavior,
    onBack: () -> Unit,
    onOpenLyricsSettings: (() -> Unit)?,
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
    showExtendedMetadata: Boolean,
    onClick: () -> Unit
) {
    val imageSize by rememberArtworkDimensions(song.picUrl, enabled = showCover)
    val display = searchResultDisplay(song, showCover, showExtendedMetadata, imageSize)
    Card(
        modifier = Modifier.padding(bottom = 6.dp)
            .clip(RoundedCornerShape(CardDefaults.CornerRadius))
            .clickable(onClick = onClick)
    ) {
        Box(Modifier.fillMaxWidth().padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                if (showCover) {
                    Box(
                        Modifier.size(72.dp).clip(RoundedCornerShape(8.dp)).background(LyricoColors.coverPlaceholder)
                    ) {
                        PreviewableImage(
                            model = song.picUrl,
                            onClick = onClick,
                            contentDescription = song.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            placeholder = rememberTintedPainter(
                                painterResource(R.drawable.ic_album_24dp), LyricoColors.coverPlaceholderIcon
                            ),
                            error = rememberTintedPainter(
                                painterResource(R.drawable.ic_album_24dp), LyricoColors.coverPlaceholderIcon
                            )
                        )
                        Box(
                            Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, MiuixTheme.colorScheme.onSecondaryContainer)
                                )
                            )
                        ) {
                            imageSize?.let {
                                Text(
                                    text = "${it.first}×${it.second}",
                                    color = if (isDarkTheme) Color.Black else Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.align(Alignment.Center).padding(bottom = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                }
                Column(Modifier.weight(1f)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = display.title,
                            style = MiuixTheme.textStyles.body1,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        SearchResultBadgeMiuix(display.pluginName)
                    }
                    if (display.artistAlbum.isNotEmpty()) {
                        Text(
                            text = display.artistAlbum,
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (display.extraInfo.isNotEmpty()) SearchResultMetadataTextMiuix(display.extraInfo)
                    if (display.lyricist.isNotBlank()) {
                        SearchResultMetadataTextMiuix(stringResource(R.string.label_lyricist) + ": " + display.lyricist)
                    }
                    if (display.composer.isNotBlank()) {
                        SearchResultMetadataTextMiuix(stringResource(R.string.label_composer) + ": " + display.composer)
                    }
                    if (display.comment.isNotBlank()) {
                        SearchResultMetadataTextMiuix(
                            stringResource(R.string.label_comment) + ": " + display.comment, maxLines = 2
                        )
                    }
                }
            }
            if (display.duration.isNotBlank()) {
                SearchResultBadgeMiuix(display.duration, Modifier.align(Alignment.BottomEnd))
            }
        }
    }
}

@Composable
private fun SearchResultMetadataTextMiuix(text: String, maxLines: Int = 1) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.footnote2,
        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun SearchResultBadgeMiuix(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(999.dp))
            .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = MiuixTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
