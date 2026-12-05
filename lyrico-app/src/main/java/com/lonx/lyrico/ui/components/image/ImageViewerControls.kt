package com.lonx.lyrico.ui.components.image

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.ScaleFactor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.lonx.lyrico.R
import com.lonx.lyrico.data.artwork.ArtistPosterFile
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.progress.AppCircularProgressIndicator
import com.lonx.lyrico.ui.theme.LocalUiEngine
import kotlinx.coroutines.flow.distinctUntilChanged
import net.engawapg.lib.zoomable.ScrollGesturePropagation
import net.engawapg.lib.zoomable.rememberZoomState
import net.engawapg.lib.zoomable.zoomable
import kotlin.math.abs

@Composable
internal fun PreviewAction(icon: ImageVector, label: String, enabled: Boolean,
    background: Color, tint: Color, wide: Boolean = false, onClick: () -> Unit) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> PreviewActionSalt(icon, label, enabled, background, tint, wide, onClick)
        UiEngine.MIUIX -> PreviewActionMiuix(icon, label, enabled, background, tint, wide, onClick)
    }
}

@Composable
internal fun ViewerThumbnailStrip(items: List<ImageViewerItem>, currentPage: Int, enabled: Boolean, onSelect: (Int) -> Unit) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = currentPage)
    val dragged by state.interactionSource.collectIsDraggedAsState()
    var scrubbing by remember { mutableStateOf(false) }
    val selectedPage by rememberUpdatedState(currentPage)
    val select by rememberUpdatedState(onSelect)
    val canSelect by rememberUpdatedState(enabled)
    val keys = remember(items) { items.map { it.key } }
    LaunchedEffect(dragged) { if (dragged) scrubbing = true }
    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress }.collect { if (!it) scrubbing = false }
    }
    // Only a user's drag/fling drives the main image. Automatic centring never feeds back into selection.
    LaunchedEffect(state, keys) {
        snapshotFlow {
            if (!scrubbing || !canSelect) null else {
                val layout = state.layoutInfo
                val centre = (layout.viewportStartOffset + layout.viewportEndOffset) / 2f
                val closest = layout.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2f - centre) }
                val selected = layout.visibleItemsInfo.firstOrNull { it.index == selectedPage }
                val distance = closest?.let { abs(it.offset + it.size / 2f - centre) }
                val selectedDistance = selected?.let { abs(it.offset + it.size / 2f - centre) }
                // Small hysteresis keeps changing thumbnail widths from oscillating at a boundary.
                closest?.index?.takeIf { distance != null && (selectedDistance == null || distance + 6f < selectedDistance) }
            }
        }.distinctUntilChanged().collect { index -> if (index != null && index != selectedPage) select(index) }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        val sidePadding = (maxWidth / 2 - 40.dp).coerceAtLeast(0.dp)
        LaunchedEffect(keys, currentPage, scrubbing, maxWidth) {
            if (!scrubbing) state.animateScrollToItem(currentPage)
        }
        LazyRow(state = state, userScrollEnabled = enabled,
            contentPadding = PaddingValues(horizontal = sidePadding),
            horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            itemsIndexed(items, key = { _, item -> item.key }) { index, item ->
                val selected = index == currentPage
                val width by animateDpAsState(if (selected) 64.dp else 28.dp, tween(220), label = "image-thumbnail-width")
                val gap by animateDpAsState(if (selected) 8.dp else 2.dp, tween(220), label = "image-thumbnail-gap")
                Box(Modifier.width(width + gap * 2).height(48.dp).clip(RoundedCornerShape(8.dp))
                    .selectable(selected = selected, enabled = enabled, role = Role.Button, onClick = { onSelect(index) }),
                    contentAlignment = Alignment.Center) {
                    Box(Modifier.width(width).height(40.dp).clip(RoundedCornerShape(4.dp))
                        .then(if (selected) Modifier.border(2.dp, Color.White, RoundedCornerShape(4.dp)) else Modifier)
                        .background(Color(0xFF202020)), contentAlignment = Alignment.Center) {
                        val context = LocalContext.current
                        val request = remember(item) {
                            ImageRequest.Builder(context).data(if (item.isVideo) ArtistPosterFile(item.videoUri, item.name, item.revision)
                                else item.model).size(192)
                                .memoryCacheKey("image-thumb:${item.cacheKey}")
                                .diskCacheKey("image-thumb:${item.cacheKey}").build()
                        }
                        var failed by remember(request) { mutableStateOf(false) }
                        AsyncImage(request, item.name, Modifier.fillMaxSize().padding(if (selected) 2.dp else 0.dp),
                            contentScale = ContentScale.Crop, onError = { failed = true }, onSuccess = { failed = false })
                        if (failed) ViewerOverlayIcon(LucideIcons.Image, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
                        if (item.isVideo) ViewerOverlayIcon(LucideIcons.Play, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun ViewerInformation(item: ImageViewerItem, info: ImageViewerInfo?, loading: Boolean, failed: Boolean,
    onRetry: () -> Unit, headerGesture: Modifier) {
    val state = rememberScrollState()
    when (LocalUiEngine.current) {
        UiEngine.SALT -> ViewerInformationSalt(item, info, loading, failed, onRetry, headerGesture, state)
        UiEngine.MIUIX -> ViewerInformationMiuix(item, info, loading, failed, onRetry, headerGesture, state)
    }
}

@Composable
internal fun ViewerImage(item: ImageViewerItem, modifier: Modifier, fillProgress: Float,
    fullImageSize: Size, infoImageSize: Size, gesturesEnabled: Boolean, transitioning: Boolean,
    selected: Boolean, onTap: () -> Unit) {
    val context = LocalContext.current
    val request = remember(item, fullImageSize) {
        ImageRequest.Builder(context).data(item.model)
            .size(fullImageSize.width.toInt().coerceAtLeast(1), fullImageSize.height.toInt().coerceAtLeast(1))
            .memoryCacheKey("image-viewer:${item.cacheKey}")
            .diskCacheKey("image-viewer:${item.cacheKey}").build()
    }
    val scale = remember(fillProgress, fullImageSize, infoImageSize) {
        object : ContentScale {
            override fun computeScaleFactor(srcSize: Size, dstSize: Size): ScaleFactor {
                // Both endpoints stay fixed while the visible image region shrinks.
                val fit = ContentScale.Fit.computeScaleFactor(srcSize, fullImageSize)
                val crop = ContentScale.Crop.computeScaleFactor(srcSize, infoImageSize)
                return ScaleFactor(fit.scaleX + (crop.scaleX - fit.scaleX) * fillProgress,
                    fit.scaleY + (crop.scaleY - fit.scaleY) * fillProgress)
            }
        }
    }
    var sourceSize by remember(request) { mutableStateOf(Size.Zero) }
    var viewportSize by remember { mutableStateOf(Size.Zero) }
    val zoomState = rememberZoomState(maxScale = 5f)
    val informationLayout = fillProgress > 0f
    LaunchedEffect(sourceSize, viewportSize, fillProgress == 1f) {
        // In information mode the visible crop fills the viewport. In normal mode,
        // use the image's intrinsic dimensions so letterboxing is not treated as image content.
        zoomState.setContentSize(if (fillProgress == 1f) viewportSize else sourceSize)
    }
    LaunchedEffect(selected, informationLayout) {
        if (!selected || informationLayout) zoomState.reset()
    }
    var failed by remember(request) { mutableStateOf(false) }
    var loading by remember(request) { mutableStateOf(true) }
    Box(modifier.onSizeChanged { viewportSize = it.toSize() }
        .zoomable(zoomState = zoomState, zoomEnabled = gesturesEnabled && !transitioning && !loading && !failed,
            scrollGesturePropagation = ScrollGesturePropagation.ContentEdge,
            enableOneFingerZoom = false, onTap = { onTap() }), contentAlignment = Alignment.Center) {
        AsyncImage(request, item.name, Modifier.fillMaxSize(), contentScale = scale,
            onSuccess = { sourceSize = it.painter.intrinsicSize; loading = false; failed = false },
            onError = { loading = false; failed = true })
        if (loading) ViewerProgressIndicator()
        if (failed) ViewerErrorText(stringResource(R.string.image_viewer_error))
    }
}

@Composable
internal fun ViewerOverlayIcon(icon: ImageVector, description: String?, tint: Color, modifier: Modifier) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> ViewerOverlayIconSalt(icon, description, tint, modifier)
        UiEngine.MIUIX -> ViewerOverlayIconMiuix(icon, description, tint, modifier)
    }
}
@Composable
internal fun ViewerErrorText(text: String) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> ViewerErrorTextSalt(text)
        UiEngine.MIUIX -> ViewerErrorTextMiuix(text)
    }
}
@Composable
internal fun ViewerProgressIndicator(modifier: Modifier = Modifier) {
    AppCircularProgressIndicator(modifier = modifier)
}
