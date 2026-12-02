package com.lonx.lyrico.ui.screens.edit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.PagerDotsIndicator
import com.lonx.lyrico.ui.components.image.ImageViewerItem
import com.lonx.lyrico.ui.components.image.PreviewableImage
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch


@Composable
internal fun CoverSectionSalt(
    coverUri: Any?,
    title: String,
    artist: String,
    picturePages: List<PicturePagerItem>,
    pagerState: PagerState,
    pagerScope: CoroutineScope,
    currentPage: Int,
    viewerItems: List<ImageViewerItem>,
    currentImageSource: Any?,
    imageSize: Pair<Int, Int>?,
) {
    RoundedColumn {
        Box(Modifier.fillMaxWidth().height(220.dp)) {
            AsyncImage(
                model = currentImageSource ?: coverUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize().graphicsLayer { alpha = 0.15f },
            )
            Box(
                modifier = Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            SaltTheme.colors.subBackground.copy(alpha = 0.6f),
                            SaltTheme.colors.subBackground.copy(alpha = 0.95f),
                        )
                    )
                )
            )
            Row(
                modifier = Modifier.matchParentSize().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.size(160.dp).clip(RoundedCornerShape(12.dp))
                            .background(SaltTheme.colors.subText.copy(alpha = 0.1f)),
                    ) { page ->
                        val item = picturePages[page]
                        Box(Modifier.fillMaxSize().clickable { item.onClick() }) {
                            PreviewableImage(
                                model = item.source,
                                onClick = item.onClick,
                                viewerItems = viewerItems,
                                viewerInitialPage = viewerItems.indexOfFirst { it.key == "page:$page" }.coerceAtLeast(0),
                                contentDescription = item.editLabel,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize(),
                                placeholder = painterResource(id = R.drawable.ic_album_24dp),
                                error = painterResource(id = R.drawable.ic_album_24dp),
                            )
                            PictureOverlayBadges(item, page == currentPage, imageSize)
                        }
                    }
                    if (picturePages.size > 1) {
                        Spacer(Modifier.height(8.dp))
                        PagerDotsIndicator(
                            pageCount = picturePages.size,
                            currentPage = currentPage,
                            activeColor = SaltTheme.colors.text,
                            inactiveColor = SaltTheme.colors.subText.copy(alpha = 0.4f),
                            pageDescriptions = picturePages.map { it.label },
                            onPageClick = { target -> pagerScope.launch { pagerState.animateScrollToPage(target) } },
                        )
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                    Text(
                        text = title.ifEmpty { stringResource(R.string.edit_metadata_default_title) },
                        style = SaltTheme.textStyles.main,
                        color = SaltTheme.colors.text,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (artist.isNotEmpty()) {
                        Text(
                            text = artist,
                            style = SaltTheme.textStyles.sub,
                            color = SaltTheme.colors.subText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
