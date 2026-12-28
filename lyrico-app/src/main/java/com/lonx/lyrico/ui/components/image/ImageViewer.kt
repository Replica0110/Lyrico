package com.lonx.lyrico.ui.components.image

import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.crop.ImageCropperSheet
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.components.message.TopMessageDialogLayer
import com.lonx.lyrico.ui.theme.LocalUiEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class PreviewCrop(val key: String, val media: ImageViewerItem, val bitmap: android.graphics.Bitmap)

/**
 * 预览顶栏菜单的一项；可用状态由原生菜单组件处理。
 */
internal data class ImageViewerMenuAction(
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val tone: PreferenceIconTone = PreferenceIconTone.Tools,
    val enabled: Boolean = true,
    val summary: String? = null,
    val onClick: () -> Unit,
)

@Composable
internal fun ImageViewer(
    items: List<ImageViewerItem>,
    initialPage: Int = 0,
    title: (Int) -> String = { items[it].name },
    onCrop: ((Int, android.graphics.Bitmap) -> Unit)? = null,
    cropTitle: String = stringResource(R.string.image_viewer_crop),
    showShare: Boolean = true,
    showInfo: Boolean = true,
    actionsEnabled: Boolean = true,
    menuActions: ((Int) -> List<ImageViewerMenuAction>)? = null,
    onCurrentChanged: ((Int) -> Unit)? = null,
    dialogs: @Composable () -> Unit = {},
    onDismiss: () -> Unit
) {
    if (items.isEmpty()) return
    // 补齐图片或按新文件名重排时，即使总数不变，选中图片的下标也可能改变。
    val pageKeys = remember(items) { items.map { it.key } }
    val pager = key(pageKeys) {
        rememberPagerState(initialPage = initialPage.coerceIn(items.indices), pageCount = { items.size })
    }
    val currentPage = pager.currentPage.coerceIn(items.indices)
    val current = items[currentPage]
    LaunchedEffect(current.key) { onCurrentChanged?.invoke(currentPage) }
    val context = LocalContext.current
    val messages = LocalTopMessages.current
    val scope = rememberCoroutineScope()
    val posterReader: com.lonx.lyrico.data.artwork.ArtistPosterReader = org.koin.compose.koinInject()
    val imageFetcher: com.lonx.lyrico.data.song.tag.ImageBytesFetcher = org.koin.compose.koinInject()
    var chromeVisible by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    val infoProgress = remember { Animatable(0f) }
    var info by remember { mutableStateOf<ImageViewerInfo?>(null) }
    var infoLoading by remember { mutableStateOf(false) }
    var infoError by remember { mutableStateOf(false) }
    var infoRetry by remember { mutableIntStateOf(0) }
    var showCrop by remember { mutableStateOf(false) }
    var crop by remember { mutableStateOf<PreviewCrop?>(null) }
    var infoDragging by remember { mutableStateOf(false) }
    var previewMenuExpanded by remember { mutableStateOf(false) }
    var dragPosition by remember { mutableFloatStateOf(0f) }
    val infoOpen = infoProgress.targetValue > 0f

    fun setInfo(open: Boolean) {
        chromeVisible = true
        scope.launch { infoProgress.animateTo(if (open) 1f else 0f, tween(320, easing = FastOutSlowInEasing)) }
    }
    fun toggleChrome() {
        if (infoProgress.value > 0f || infoOpen) {
            setInfo(false)
            chromeVisible = false
        } else chromeVisible = !chromeVisible
    }
    fun dismiss() { if (infoProgress.value > 0f || infoOpen) setInfo(false) else onDismiss() }
    fun action(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try { block() }
            catch (error: CancellationException) { throw error }
            catch (_: Exception) {
                messages.show(context.getString(R.string.image_viewer_error), MessageKind.Error)
            } finally { busy = false }
        }
    }
    LaunchedEffect(current, infoOpen, infoRetry) {
        if (showInfo && infoOpen) {
            info = null
            infoError = false
            infoLoading = true
            try { info = withContext(Dispatchers.IO) { current.readInfo(context, posterReader, imageFetcher) } }
            catch (error: CancellationException) { throw error }
            catch (_: Exception) { infoError = true }
            finally { infoLoading = false }
        }
    }
    Dialog(onDismissRequest = ::dismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        TopMessageDialogLayer()
        ImageViewerHost { imageSource ->
            BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding()) {
                val panelHeight = maxHeight * 0.48f
                val panelPixels = with(androidx.compose.ui.platform.LocalDensity.current) { panelHeight.roundToPx().toFloat() }
                val fullImageSize = with(androidx.compose.ui.platform.LocalDensity.current) { Size(maxWidth.roundToPx().toFloat(), maxHeight.roundToPx().toFloat()) }
                val infoImageSize = Size(fullImageSize.width, fullImageSize.height - panelPixels)
                val dragEnabled = !busy && crop == null
                val dragState = rememberDraggableState { delta ->
                    dragPosition = (dragPosition - delta / panelPixels.coerceAtLeast(1f)).coerceIn(0f, 1f)
                    scope.launch { infoProgress.snapTo(dragPosition) }
                }
                val verticalGesture = Modifier.draggable(
                    state = dragState, orientation = Orientation.Vertical, enabled = dragEnabled && showInfo,
                    onDragStarted = { infoDragging = true; dragPosition = infoProgress.value; chromeVisible = true },
                    onDragStopped = { velocity ->
                        infoDragging = false
                        setInfo(when { velocity < -400f -> true; velocity > 400f -> false; else -> dragPosition > 0.4f })
                    }
                )
                val progress = infoProgress.value
                // 压在图片上的黑底/白字渐变与图片合成，不随引擎取色。
                val palette = when (LocalUiEngine.current) {
                    UiEngine.SALT -> imageViewerPaletteSalt()
                    UiEngine.MIUIX -> imageViewerPaletteMiuix()
                }
                val panelColor = palette.panel
                val actionBackground = lerp(Color(0xFF202020), palette.actionBackground, progress)
                val actionTint = lerp(Color.White.copy(alpha = 0.9f), palette.actionTint, progress)
                Column(Modifier.fillMaxSize().then(imageSource)) {
                    Box(Modifier.fillMaxWidth().weight(1f).clipToBounds().then(verticalGesture)) {
                        HorizontalPager(pager, modifier = Modifier.fillMaxSize(), key = { items[it].key },
                            userScrollEnabled = dragEnabled) { page ->
                            val item = items[page]
                            if (item.isVideo) {
                                if (page == currentPage) {
                                    var failed by remember(item.key) { mutableStateOf(false) }
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        AndroidView(factory = { videoContext ->
                                            VideoView(videoContext).apply {
                                                setVideoURI(item.videoUri.toUri())
                                                setMediaController(MediaController(videoContext).also { it.setAnchorView(this) })
                                                setOnPreparedListener { start() }
                                                setOnErrorListener { _, _, _ -> failed = true; true }
                                            }
                                        }, modifier = Modifier.fillMaxSize(), onRelease = { it.stopPlayback() })
                                        if (failed) ViewerErrorText(stringResource(R.string.image_viewer_error))
                                    }
                                }
                            } else {
                                ViewerImage(item, Modifier.fillMaxSize(), fillProgress = progress,
                                    fullImageSize = fullImageSize, infoImageSize = infoImageSize,
                                    gesturesEnabled = dragEnabled, transitioning = infoDragging || infoProgress.isRunning,
                                    selected = page == currentPage, onTap = ::toggleChrome)
                            }
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(panelHeight * progress).clipToBounds().background(panelColor)) {
                        ViewerInformation(current, info, infoLoading, infoError, { infoRetry++ }, verticalGesture)
                    }
                }
                AnimatedVisibility(chromeVisible && progress < 0.02f, modifier = Modifier.align(Alignment.TopCenter),
                    enter = fadeIn(tween(220)) + slideInVertically(tween(220)) { -it / 3 },
                    exit = fadeOut(tween(220)) + slideOutVertically(tween(220)) { -it / 3 }) {
                    ImageViewerHeader(title(currentPage), currentPage, items.size, !busy && actionsEnabled,
                        menuActions?.invoke(currentPage), previewMenuExpanded, { previewMenuExpanded = it }, ::dismiss)
                }
                AnimatedVisibility(chromeVisible && (showShare || showInfo || onCrop != null || items.size > 1),
                    modifier = Modifier.align(Alignment.BottomCenter),
                    enter = fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 3 },
                    exit = fadeOut(tween(220)) + slideOutVertically(tween(220)) { it / 3 }) {
                    Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent,
                        lerp(Color.Black.copy(alpha = 0.92f), panelColor, progress))))
                        .padding(top = 16.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        AnimatedVisibility(items.size > 1 && progress < 0.02f, enter = fadeIn(tween(220)), exit = fadeOut(tween(220))) {
                            ViewerThumbnailStrip(items, currentPage, enabled = !busy && crop == null) { index ->
                                scope.launch { pager.animateScrollToPage(index) }
                            }
                        }
                        Box(Modifier.widthIn(max = 420.dp).fillMaxWidth().height(48.dp).padding(horizontal = 24.dp)) {
                            Box(Modifier.align(Alignment.CenterStart)) {
                                if (showShare) PreviewAction(LucideIcons.Share2, stringResource(R.string.action_share), !busy, actionBackground, actionTint) {
                                    action {
                                        val intent = withContext(Dispatchers.IO) { current.shareIntent(context, posterReader, imageFetcher) }
                                        context.startActivity(android.content.Intent.createChooser(intent, null))
                                    }
                                }
                            }
                            Box(Modifier.align(Alignment.Center)) {
                                if (!current.isVideo && onCrop != null) PreviewAction(LucideIcons.Crop, stringResource(R.string.image_viewer_crop),
                                    !busy && actionsEnabled, actionBackground, actionTint, wide = true) {
                                    action {
                                        crop = PreviewCrop(current.key, current, requireNotNull(withContext(Dispatchers.IO) { current.readBitmap(context, posterReader, imageFetcher) }))
                                        showCrop = true
                                    }
                                }
                            }
                            Box(Modifier.align(Alignment.CenterEnd)) {
                                if (showInfo) PreviewAction(LucideIcons.Info, stringResource(R.string.image_viewer_info), !busy,
                                    actionBackground, actionTint) { setInfo(!infoOpen) }
                            }
                        }
                    }
                }
                if (busy) ViewerProgressIndicator(modifier = Modifier.align(Alignment.Center))
                ImageCropperSheet(show = showCrop, bitmap = crop?.bitmap, title = cropTitle,
                    onCrop = { bitmap ->
                        val target = crop
                        val index = items.indexOfFirst { target != null && it.key == target.key && it == target.media }
                        if (index >= 0) onCrop?.invoke(index, bitmap)
                        else messages.show(context.getString(R.string.image_viewer_operation_failed), MessageKind.Error)
                        onDismiss()
                    }, onDismissRequest = { showCrop = false }, onDismissFinished = { if (!showCrop) crop = null })
                dialogs()
            }
        }
    }
}

@Composable
private fun ImageViewerHost(content: @Composable (Modifier) -> Unit) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> ImageViewerHostSalt { content(Modifier) }
        UiEngine.MIUIX -> ImageViewerHostMiuix(content)
    }
}

@Composable
private fun ImageViewerHeader(
    title: String, currentPage: Int, itemCount: Int, enabled: Boolean,
    actions: List<ImageViewerMenuAction>?, expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit, onDismiss: () -> Unit,
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> ImageViewerHeaderSalt(title, currentPage, itemCount, enabled, actions, expanded, onExpandedChange, onDismiss)
        UiEngine.MIUIX -> ImageViewerHeaderMiuix(title, currentPage, itemCount, enabled, actions, expanded, onExpandedChange, onDismiss)
    }
}
