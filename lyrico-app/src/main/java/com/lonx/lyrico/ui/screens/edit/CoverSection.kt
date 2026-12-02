package com.lonx.lyrico.ui.screens.edit

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import coil3.compose.AsyncImage
import com.lonx.audiotag.model.AudioPicture
import com.lonx.audiotag.model.type
import com.lonx.lyrico.R
import com.lonx.lyrico.data.artwork.ArtistPosterReader
import com.lonx.lyrico.data.artwork.CoverRequest
import com.lonx.lyrico.data.artwork.CoverSourceType
import com.lonx.lyrico.data.artwork.getCoverSourceType
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.domain.poster.ResolvedArtistPoster
import com.lonx.lyrico.ui.components.PagerDotsIndicator
import com.lonx.lyrico.ui.components.image.ImageViewerItem
import com.lonx.lyrico.ui.components.image.PreviewableImage
import com.lonx.lyrico.ui.components.image.rememberTintedPainter
import com.lonx.lyrico.ui.components.image.resolveForPreview
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.lonx.lyrico.ui.theme.LyricoColors
import com.moriafly.salt.ui.Text as SaltText
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import top.yukonga.miuix.kmp.basic.Text


private val ArtistImageUnmatchedBadgeColor = Color(0xFFB45309).copy(alpha = 0.9f)

internal sealed interface CropRequest {
    data object Cover : CropRequest
    data class ArtistImage(val target: AudioPicture) : CropRequest
    data class ExternalArtistImage(val target: ResolvedArtistPoster.File) : CropRequest
}

internal fun isArtistPictureModified(
    picture: AudioPicture,
    originals: List<AudioPicture>
): Boolean = originals.none {
    it.type == picture.type &&
        it.description == picture.description &&
        it.data.contentEquals(picture.data)
}

internal data class PicturePagerItem(
    val label: String,
    val editLabel: String,
    val source: Any?,
    val isModified: Boolean,
    val isUnmatched: Boolean = false,
    val sourceLabel: String? = null,
    val onClick: () -> Unit,
    val onRevertClick: () -> Unit
)

@Composable
internal fun CoverSection(
    coverUri: Any?,
    title: String,
    artist: String,
    pages: List<PicturePagerItem>,
    pagerState: PagerState,
) {
    val context = LocalContext.current
    val posterReader: ArtistPosterReader = koinInject()
    val picturePages = pages
    val pagerScope = rememberCoroutineScope()
    val currentPage = pagerState.currentPage.coerceIn(0, picturePages.lastIndex)
    val viewerCandidates = picturePages.mapIndexedNotNull { index, picture ->
        ImageViewerItem.from(picture.source, picture.label)?.copy(key = "page:$index")
    }
    val viewerItems by key(viewerCandidates) {
        produceState(emptyList<ImageViewerItem>(), viewerCandidates) {
            value = viewerCandidates.mapNotNull { it.resolveForPreview(context, posterReader) }
        }
    }
    val currentImageSource = picturePages[currentPage].source
    var imageSize by remember(currentImageSource) { mutableStateOf<Pair<Int, Int>?>(null) }
    LaunchedEffect(currentImageSource) {
        if (currentImageSource != null) {
            imageSize = withContext(Dispatchers.IO) {
                try {
                    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    if (currentImageSource is CoverRequest) {
                        val bytes = posterReader.resolve(currentImageSource)?.bytes
                        if (bytes != null && bytes.isNotEmpty()) {
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                        }
                    } else {
                        when (getCoverSourceType(currentImageSource)) {
                            CoverSourceType.BYTE_ARRAY -> {
                                val bytes = currentImageSource as ByteArray
                                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                            }
                            CoverSourceType.BITMAP -> {
                                val bitmap = currentImageSource as Bitmap
                                return@withContext bitmap.width to bitmap.height
                            }
                            CoverSourceType.NETWORK_URL -> {
                                URL(currentImageSource.toString().trim()).openStream().use { stream ->
                                    BitmapFactory.decodeStream(stream, null, options)
                                }
                            }
                            CoverSourceType.CONTENT_OR_FILE_URI, CoverSourceType.URI -> {
                                val uri = when (currentImageSource) {
                                    is Uri -> currentImageSource
                                    is String -> currentImageSource.trim().toUri()
                                    else -> null
                                }
                                uri?.let {
                                    context.contentResolver.openInputStream(it)?.use { stream ->
                                        BitmapFactory.decodeStream(stream, null, options)
                                    }
                                }
                            }
                            CoverSourceType.FILE_PATH -> BitmapFactory.decodeFile(currentImageSource.toString().trim(), options)
                            CoverSourceType.UNSUPPORTED -> {}
                        }
                    }
                    if (options.outWidth > 0 && options.outHeight > 0) options.outWidth to options.outHeight else null
                } catch (e: Exception) {
                    e.printStackTrace()
                    null
                }
            }
        } else imageSize = null
    }
    if (LocalUiEngine.current == UiEngine.SALT) {
        CoverSectionSalt(
            coverUri, title, artist, picturePages, pagerState, pagerScope,
            currentPage, viewerItems, currentImageSource, imageSize,
        )
    } else {
        CoverSectionMiuix(
            coverUri, title, artist, picturePages, pagerState, pagerScope,
            currentPage, viewerItems, currentImageSource, imageSize,
        )
    }
}

@Composable
internal fun BoxScope.PictureOverlayBadges(
    item: PicturePagerItem,
    isCurrentPage: Boolean,
    imageSize: Pair<Int, Int>?,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(6.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.Top) {
            Box(Modifier.weight(1f)) {
                PictureBadge(
                    text = item.label,
                    background = if (item.isUnmatched) ArtistImageUnmatchedBadgeColor else Color.Black.copy(alpha = 0.6f),
                )
            }
            AnimatedVisibility(
                visible = item.isModified,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
            ) {
                Box(
                    modifier = Modifier.padding(start = 4.dp).clip(CircleShape)
                        .background(LyricoColors.modifiedBadgeBackground.copy(alpha = 0.95f))
                        .clickable { item.onRevertClick() }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    PictureBadgeText(stringResource(R.string.action_undo), LyricoColors.modifiedText)
                }
            }
        }
        val info = listOfNotNull(
            imageSize?.takeIf { isCurrentPage }?.let { "${it.first}×${it.second}" },
            item.sourceLabel?.takeIf { isCurrentPage && imageSize != null },
        ).joinToString("\n")
        if (info.isNotEmpty()) PictureBadge(text = info, fontSize = 9.sp)
    }
}

@Composable
private fun PictureBadge(
    text: String,
    modifier: Modifier = Modifier,
    background: Color = Color.Black.copy(alpha = 0.6f),
    fontSize: TextUnit = 10.sp,
) {
    Box(modifier.background(background, RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {
        PictureBadgeText(text, Color.White, fontSize)
    }
}

@Composable
private fun PictureBadgeText(text: String, color: Color, fontSize: TextUnit = 10.sp) {
    if (LocalUiEngine.current == UiEngine.SALT) {
        SaltText(
            text = text, color = color, fontSize = fontSize, fontWeight = FontWeight.Bold,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
    } else {
        Text(
            text = text, color = color, fontSize = fontSize, fontWeight = FontWeight.Bold,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
    }
}
