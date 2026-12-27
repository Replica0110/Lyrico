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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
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
import com.lonx.audiotag.model.AudioPicture
import com.lonx.audiotag.model.type
import com.lonx.lyrico.R
import com.lonx.lyrico.data.artwork.ArtworkDimensionsReader
import com.lonx.lyrico.data.artwork.CoverRequest
import com.lonx.lyrico.data.artwork.CoverSourceType
import com.lonx.lyrico.data.artwork.getCoverSourceType
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.domain.poster.ResolvedArtistPoster
import com.lonx.lyrico.ui.components.PagerDotsIndicator
import com.lonx.lyrico.ui.components.image.ImageViewerItem
import com.lonx.lyrico.ui.components.image.ImageViewerSource
import com.lonx.lyrico.ui.components.image.PreviewableImage
import com.lonx.lyrico.ui.components.image.rememberTintedPainter
import com.lonx.lyrico.ui.components.poster.viewerItem
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.lonx.lyrico.ui.theme.LyricoColors
import com.moriafly.salt.ui.SaltTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.moriafly.salt.ui.Text as SaltText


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
    val onRevertClick: () -> Unit,
    val onCancelUndoClick: (() -> Unit)? = null,
) {
    // 外置图片由编辑页统一读取，不让相邻页的 Coil 再发一次请求。
    val imageModel: Any? get() = when (source) {
        is ResolvedArtistPoster.File -> source.bytes
        is CoverRequest -> null
        else -> source
    }
}

/** 只持有滑动过程涉及的图片，同一页从目标变为当前页时保留读图任务和结果。 */
@Composable
internal fun rememberPicturePages(
    slots: List<PicturePagerItem>,
    activePages: Set<Int>,
    read: suspend (CoverRequest) -> ResolvedArtistPoster.File?,
): List<PicturePagerItem> = slots.mapIndexed { index, slot ->
    val request = slot.source as? CoverRequest
    if (request == null || index !in activePages) return@mapIndexed slot
    key(index, request) {
        val poster by produceState<ResolvedArtistPoster.File?>(null) {
            value = try {
                read(request)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                android.util.Log.w("EditMetadata", "Cannot resolve external artist poster", error)
                null
            }
        }
        slot.copy(source = poster)
    }
}

// Keep empty slots until the tapped page has been matched to its actual image.
internal fun List<PicturePagerItem>.viewerCandidates(): List<ImageViewerItem?> = mapIndexed { index, page ->
    val key = "page:$index"
    when (val source = page.source) {
        is ResolvedArtistPoster.File -> source.viewerItem().copy(key = key, name = page.label)
        is ByteArray -> source.takeIf { it.isNotEmpty() }?.let {
            ImageViewerItem(key, page.label, ImageViewerSource.Bytes(it))
        }
        else -> ImageViewerItem.from(source, page.label)?.copy(key = key)
    }
}

@Composable
internal fun CoverSection(
    coverUri: Any?,
    title: String,
    artist: String,
    pages: List<PicturePagerItem>,
    pagerState: PagerState,
) {
    val context = LocalContext.current
    val dimensionsReader: ArtworkDimensionsReader = koinInject()
    val currentPage = pagerState.currentPage.coerceIn(0, pages.lastIndex)
    val currentImageSource = pages[currentPage].imageModel
    var imageSize by remember(currentImageSource) { mutableStateOf<Pair<Int, Int>?>(null) }
    LaunchedEffect(currentImageSource) {
        if (currentImageSource != null) {
            imageSize = withContext(Dispatchers.IO) {
                try {
                    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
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
                            return@withContext dimensionsReader.read(currentImageSource.toString().trim())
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
                    if (options.outWidth > 0 && options.outHeight > 0) options.outWidth to options.outHeight else null
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                }
            }
        } else imageSize = null
    }
    val background = currentImageSource ?: coverUri
    val displayTitle = title.ifEmpty { stringResource(R.string.unknown_title) }
    val pager: @Composable () -> Unit = {
        PicturePager(pages, pagerState, currentPage, imageSize)
    }
    when (LocalUiEngine.current) {
        UiEngine.SALT -> CoverSectionSalt(background, displayTitle, artist, pager)
        UiEngine.MIUIX -> CoverSectionMiuix(background, displayTitle, artist, pager)
    }
}

@Composable
private fun PicturePager(
    pages: List<PicturePagerItem>,
    pagerState: PagerState,
    currentPage: Int,
    imageSize: Pair<Int, Int>?,
) {
    val scope = rememberCoroutineScope()
    val salt = LocalUiEngine.current == UiEngine.SALT
    val icon = painterResource(R.drawable.ic_album_24dp)
    val placeholder = if (salt) icon else rememberTintedPainter(icon, LyricoColors.coverPlaceholderIcon)
    val background = if (salt) SaltTheme.colors.subText.copy(alpha = 0.1f) else MiuixTheme.colorScheme.onSurfaceContainerVariant
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.size(160.dp).clip(RoundedCornerShape(12.dp)).background(background),
        ) { page ->
            val item = pages[page]
            Box(Modifier.fillMaxSize()) {
                PreviewableImage(
                    model = item.imageModel,
                    contentDescription = item.editLabel,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop,
                    placeholder = placeholder,
                    error = placeholder,
                    onClick = item.onClick,
                    viewerItems = { pages.viewerCandidates() },
                    viewerInitialPage = page,
                )
                PictureOverlayBadges(item, isCurrentPage = page == currentPage, imageSize = imageSize)
            }
        }
        if (pages.size > 1) {
            Spacer(Modifier.height(8.dp))
            val active = if (salt) SaltTheme.colors.text else MiuixTheme.colorScheme.onSurface
            PagerDotsIndicator(
                pageCount = pages.size,
                currentPage = currentPage,
                activeColor = active,
                inactiveColor = (if (salt) SaltTheme.colors.subText else active).copy(alpha = 0.4f),
                pageDescriptions = pages.map { it.label },
                onPageClick = { target -> scope.launch { pagerState.animateScrollToPage(target) } },
            )
        }
    }
}

@Composable
private fun PictureOverlayBadges(
    item: PicturePagerItem,
    isCurrentPage: Boolean,
    imageSize: Pair<Int, Int>?,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(6.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Box(Modifier.weight(1f)) {
                PictureBadge(
                    text = item.label,
                    background = if (item.isUnmatched) ArtistImageUnmatchedBadgeColor else Color.Black.copy(alpha = 0.6f),
                )
            }
            AnimatedVisibility(
                visible = item.isModified || item.onCancelUndoClick != null,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
            ) {
                Box(
                    modifier = Modifier.padding(start = 4.dp).clip(CircleShape)
                        .background(LyricoColors.modifiedBadgeBackground.copy(alpha = 0.95f))
                        .clickable { (item.onCancelUndoClick ?: item.onRevertClick)() }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    PictureBadgeText(
                        stringResource(if (item.onCancelUndoClick != null) R.string.action_cancel_undo else R.string.action_undo),
                        LyricoColors.modifiedText,
                    )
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
