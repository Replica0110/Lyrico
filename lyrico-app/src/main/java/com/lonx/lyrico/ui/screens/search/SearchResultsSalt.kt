@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.search

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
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
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.button.PillButtonSize
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.image.PreviewableImage
import com.lonx.lyrico.ui.components.image.rememberTintedPainter
import com.lonx.lyrico.ui.components.progress.SaltCircularProgressIndicator
import com.lonx.lyrico.ui.components.scaffold.scaffoldPageWindowInsets
import com.lonx.lyrico.ui.theme.LyricoColors
import com.lonx.lyrico.ui.theme.isDarkTheme
import com.moriafly.salt.ui.Button
import com.moriafly.salt.ui.ButtonAppearance
import com.moriafly.salt.ui.Card
import com.moriafly.salt.ui.ControlSize
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.gestures.cupertino.CupertinoOverscrollEffectFactory


@Composable
internal fun SearchResultsActionsSalt(
    showSettings: Boolean,
    onSubmit: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Button(
        onClick = onSubmit,
        text = stringResource(R.string.action_search),
        modifier = Modifier.heightIn(min = 32.dp),
        size = ControlSize.Small,
        appearance = ButtonAppearance.Plain,
    )
    if (showSettings) {
        SaltIconButton(
            icon = LucideIcons.Settings,
            label = stringResource(R.string.search_settings),
            onClick = onOpenSettings
        )
    }
}

@Composable
internal fun SearchResultsSaltShell(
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
internal fun SearchResultsLoadingSalt(size: Dp) {
    SaltCircularProgressIndicator(size = size)
}

@Composable
internal fun SearchResultsPaginationFooterSalt(action: SearchPaginationAction) {
    val text = when (action) {
        is SearchPaginationAction.LoadMore -> R.string.search_load_more
        is SearchPaginationAction.LoadMoreError -> R.string.search_load_more_failed
    }
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), Alignment.Center) {
        PillButton(
            onClick = action.onClick,
            text = stringResource(text),
            style = PillButtonDefaults.style(PillButtonSize.Medium),
            colors = PillButtonDefaults.plainColors(),
        )
    }
}

@Composable
internal fun SearchResultItemSalt(
    song: SongSearchResult,
    showCover: Boolean,
    showExtendedMetadata: Boolean,
    onClick: () -> Unit
) {
    val imageSize by rememberArtworkDimensions(song.picUrl, enabled = showCover)
    val display = searchResultDisplay(song, showCover, showExtendedMetadata, imageSize)
    Card(
        modifier = Modifier.padding(bottom = 6.dp).clip(RoundedCornerShape(12.dp))
    ) {
        // 卡片底色在 modifier 之后绘制，点击涟漪必须画在 Card 内容里才看得见。
        Box(Modifier.clickable(onClick = onClick)) {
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
                                        // Salt 取卡片的前景色，浅色主题下压暗才衬得住白色尺寸文字。
                                        listOf(Color.Transparent, SaltTheme.colors.text)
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
                                style = SaltTheme.textStyles.main.copy(fontSize = 15.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = SaltTheme.colors.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            SearchResultBadgeSalt(display.pluginName)
                        }
                        if (display.artistAlbum.isNotEmpty()) {
                            Text(
                                text = display.artistAlbum,
                                style = SaltTheme.textStyles.sub.copy(fontSize = 11.sp),
                                color = SaltTheme.colors.subText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (display.extraInfo.isNotEmpty()) SearchResultMetadataTextSalt(display.extraInfo)
                        if (display.lyricist.isNotBlank()) {
                            SearchResultMetadataTextSalt(stringResource(R.string.label_lyricist) + ": " + display.lyricist)
                        }
                        if (display.composer.isNotBlank()) {
                            SearchResultMetadataTextSalt(stringResource(R.string.label_composer) + ": " + display.composer)
                        }
                        if (display.comment.isNotBlank()) {
                            SearchResultMetadataTextSalt(
                                stringResource(R.string.label_comment) + ": " + display.comment, maxLines = 2
                            )
                        }
                    }
                }
                if (display.duration.isNotBlank()) {
                    SearchResultBadgeSalt(display.duration, Modifier.align(Alignment.BottomEnd))
                }
            }
        }
    }
}

@Composable
private fun SearchResultMetadataTextSalt(text: String, maxLines: Int = 1) {
    Text(
        text = text,
        style = SaltTheme.textStyles.sub.copy(fontSize = 11.sp),
        color = SaltTheme.colors.subText,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun SearchResultBadgeSalt(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(999.dp))
            .background(SaltTheme.colors.highlight.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = SaltTheme.colors.highlight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
