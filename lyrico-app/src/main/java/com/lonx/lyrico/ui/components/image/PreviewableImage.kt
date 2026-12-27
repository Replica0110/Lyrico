package com.lonx.lyrico.ui.components.image

import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.lonx.lyrico.R
import com.lonx.lyrico.data.artwork.ArtistPosterReader
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

internal data class ImageViewerSession(val items: List<ImageViewerItem>, val initialPage: Int)

internal suspend fun resolveImageViewerSession(
    candidates: List<ImageViewerItem?>,
    initialPage: Int,
    onSelected: (ImageViewerSession) -> Unit = {},
    resolve: suspend (ImageViewerItem) -> ImageViewerItem?,
): ImageViewerSession? {
    // A missing poster must never open the cover or another artist's image instead.
    val selected = candidates.getOrNull(initialPage)?.let { resolve(it) } ?: return null
    // 先展示点中的图片，其他艺术家的海报校验不阻塞打开。
    if (candidates.size > 1) onSelected(ImageViewerSession(listOf(selected), initialPage = 0))
    val items = mutableListOf<ImageViewerItem>()
    var selectedIndex = 0
    candidates.forEachIndexed { index, candidate ->
        if (index == initialPage) {
            selectedIndex = items.size
            items += selected
        } else if (candidate != null) {
            resolve(candidate)?.let { items += it }
        }
    }
    return ImageViewerSession(items, selectedIndex)
}

/** A thumbnail with the same click action and an optional full-image long press. */
@Composable
fun PreviewableImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    placeholder: Painter? = null,
    error: Painter? = null,
    previewEnabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    viewerItems: (() -> List<ImageViewerItem?>)? = null,
    viewerInitialPage: Int = 0,
    onSuccess: ((AsyncImagePainter.State.Success) -> Unit)? = null,
    onError: ((AsyncImagePainter.State.Error) -> Unit)? = null,
) {
    var loaded by remember(model) { mutableStateOf(false) }
    var opening by remember(model, previewEnabled) { mutableStateOf(false) }
    var session by remember(model, previewEnabled) { mutableStateOf<ImageViewerSession?>(null) }
    val canPreview = previewEnabled && loaded && model != null
    if (opening && canPreview) {
        val context = LocalContext.current
        val messages = LocalTopMessages.current
        val reader: ArtistPosterReader = koinInject()
        val name = contentDescription ?: stringResource(R.string.cd_cover)
        LaunchedEffect(model, viewerInitialPage) {
            val candidates = withContext(Dispatchers.IO) {
                viewerItems?.invoke() ?: listOf(ImageViewerItem.from(model, name))
            }
            val gallery = resolveImageViewerSession(candidates, viewerInitialPage, onSelected = { session = it }) {
                it.resolveForPreview(context, reader)
            }
            if (!opening) return@LaunchedEffect
            session = gallery
            if (gallery == null) messages.show(context.getString(R.string.image_viewer_error), MessageKind.Error)
            opening = false
        }
    }
    val viewLabel = stringResource(R.string.image_viewer_view)
    val gesture = if (canPreview || onClick != null) Modifier.combinedClickable(
        onClick = {
            opening = onClick == null && canPreview
            onClick?.invoke()
        },
        onClickLabel = if (onClick != null) onClickLabel else viewLabel,
        onLongClickLabel = viewLabel,
        onLongClick = if (canPreview) ({ opening = true }) else null,
    ) else Modifier
    AsyncImage(model = model, contentDescription = contentDescription,
        modifier = modifier.then(gesture), contentScale = contentScale, placeholder = placeholder, error = error,
        onLoading = { loaded = false; opening = false },
        onSuccess = { loaded = true; onSuccess?.invoke(it) },
        onError = { loaded = false; opening = false; onError?.invoke(it) })
    session?.let {
        ImageViewer(items = it.items, initialPage = it.initialPage, onDismiss = {
            opening = false
            session = null
        })
    }
}
