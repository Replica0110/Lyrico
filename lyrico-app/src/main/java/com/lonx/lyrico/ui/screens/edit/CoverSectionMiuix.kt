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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.PagerDotsIndicator
import com.lonx.lyrico.ui.components.image.ImageViewerItem
import com.lonx.lyrico.ui.components.image.PreviewableImage
import com.lonx.lyrico.ui.components.image.rememberTintedPainter
import com.lonx.lyrico.ui.theme.LyricoColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun CoverSectionMiuix(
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
    val surfaceVariant = MiuixTheme.colorScheme.surfaceVariant
    val onSurface = MiuixTheme.colorScheme.onSurface
    val onSurfaceDim = MiuixTheme.colorScheme.onSurfaceVariantSummary
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth().height(220.dp)) {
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
                                surfaceVariant.copy(alpha = 0.6f),
                                surfaceVariant.copy(alpha = 0.95f),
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
                                .background(MiuixTheme.colorScheme.onSurfaceContainerVariant),
                        ) { page ->
                            val item = picturePages[page]
                            Box(modifier = Modifier.fillMaxSize().clickable { item.onClick() }) {
                                PreviewableImage(
                                    model = item.source,
                                    onClick = item.onClick,
                                    viewerItems = viewerItems,
                                    viewerInitialPage = viewerItems.indexOfFirst { it.key == "page:$page" }.coerceAtLeast(0),
                                    contentDescription = item.editLabel,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.matchParentSize(),
                                    placeholder = rememberTintedPainter(
                                        painter = painterResource(id = R.drawable.ic_album_24dp),
                                        tint = LyricoColors.coverPlaceholderIcon,
                                    ),
                                    error = rememberTintedPainter(
                                        painter = painterResource(id = R.drawable.ic_album_24dp),
                                        tint = LyricoColors.coverPlaceholderIcon,
                                    ),
                                )
                                PictureOverlayBadges(item, page == currentPage, imageSize)
                            }
                        }
                        if (picturePages.size > 1) {
                            Spacer(modifier = Modifier.height(8.dp))
                            PagerDotsIndicator(
                                pageCount = picturePages.size,
                                currentPage = currentPage,
                                pageDescriptions = picturePages.map { it.label },
                                onPageClick = { target -> pagerScope.launch { pagerState.animateScrollToPage(target) } },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                        Text(
                            text = title.ifEmpty { "未知曲目" },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (artist.isNotEmpty()) {
                            Text(
                                text = artist,
                                fontSize = 13.sp,
                                color = onSurfaceDim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }
    }
}
