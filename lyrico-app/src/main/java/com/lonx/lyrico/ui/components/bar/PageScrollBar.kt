package com.lonx.lyrico.ui.components.bar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollIndicatorState
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltUiApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(UnstableSaltUiApi::class)
@Composable
internal fun PageScrollBar(
    state: ScrollableState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    onScroll: (Int) -> Unit = {},
) {
    val indicator = state.scrollIndicatorState ?: return
    val scrollable by remember(state, indicator) {
        derivedStateOf {
            (state.canScrollBackward || state.canScrollForward) &&
                indicator.viewportSize > 0 && indicator.contentSize > indicator.viewportSize &&
                indicator.contentSize != Int.MAX_VALUE
        }
    }
    if (!scrollable) return

    val color = when (LocalUiEngine.current) {
        UiEngine.MIUIX -> MiuixTheme.colorScheme.onSurfaceVariantActions
        UiEngine.SALT -> SaltTheme.colors.subText
    }
    val opacity = remember(state) { Animatable(0f) }
    var dragFraction by remember(state) { mutableStateOf<Float?>(null) }
    val dragging by remember(state) { derivedStateOf { dragFraction != null } }
    val visible by remember(opacity) { derivedStateOf { opacity.value > 0f } }
    val restingOffset by remember(state, indicator) {
        derivedStateOf { if (dragging || state.isScrollInProgress) null else indicator.scrollOffset }
    }
    LaunchedEffect(state, restingOffset) {
        if (restingOffset == 0 && opacity.value == 0f) return@LaunchedEffect
        opacity.snapTo(1f)
        if (restingOffset != null) {
            delay(1000)
            opacity.animateTo(0f, tween(300))
        }
    }
    if (!visible && !dragging) return

    val currentOnScroll by rememberUpdatedState(onScroll)
    val direction = LocalLayoutDirection.current
    val density = LocalDensity.current
    val emphasis by animateFloatAsState(if (dragging) 1f else 0f, tween(120))
    BoxWithConstraints(
        modifier.fillMaxHeight()
            .padding(
                top = contentPadding.calculateTopPadding(),
                end = contentPadding.calculateEndPadding(direction),
                bottom = contentPadding.calculateBottomPadding(),
            )
            .width(24.dp),
    ) {
        val track = constraints.maxHeight
        val minLength = with(density) { 36.dp.roundToPx() }
        if (track <= minLength) return@BoxWithConstraints
        val length by remember(indicator, track, minLength) {
            derivedStateOf {
                (track * indicator.viewportSize.toFloat() / indicator.contentSize.coerceAtLeast(1))
                    .roundToInt().coerceIn(minLength, track - 1)
            }
        }
        val travel by rememberUpdatedState(track - length)
        // 仅滑块接收手势，轨道其余位置保留列表点击与滑选。
        Canvas(
            Modifier.offset {
                val fraction = dragFraction ?: indicator.fraction()
                IntOffset(0, (fraction * travel).roundToInt())
            }
                .fillMaxWidth()
                .height(with(density) { length.toDp() })
                .pointerInput(state, indicator) {
                    coroutineScope {
                        var seek: Job? = null
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            down.consume()
                            var fraction = indicator.fraction()
                            dragFraction = fraction
                            seek?.cancel()
                            seek = launch { state.stopScroll() }
                            var completed = false
                            try {
                                completed = verticalDrag(down.id) { change ->
                                    val delta = change.positionChange().y
                                    change.consume()
                                    fraction = (fraction + delta / travel).coerceIn(0f, 1f)
                                    dragFraction = fraction
                                    seek?.cancel()
                                    seek = launch {
                                        state.seekToFraction(indicator, fraction)
                                        currentOnScroll(indicator.scrollOffset)
                                    }
                                }
                            } finally {
                                // 正常抬手保留最后一次定位，取消时不能让挂起的定位继续修改列表。
                                if (!completed) seek?.cancel()
                                dragFraction = null
                            }
                        }
                    }
                },
        ) {
            val width = (3.5f + emphasis * 2.5f).dp.toPx()
            val inset = 4.dp.toPx()
            val x = if (layoutDirection == LayoutDirection.Rtl) inset else size.width - width - inset
            drawRoundRect(
                color = color,
                topLeft = Offset(x, 0f),
                size = Size(width, size.height),
                cornerRadius = CornerRadius(width / 2f),
                alpha = opacity.value * (0.6f + emphasis * 0.4f),
            )
        }
    }
}

private fun ScrollIndicatorState.fraction(): Float =
    (scrollOffset.toFloat() / (contentSize - viewportSize).coerceAtLeast(1)).coerceIn(0f, 1f)

private suspend fun ScrollableState.seekToFraction(indicator: ScrollIndicatorState, fraction: Float) {
    val target = (indicator.contentSize - indicator.viewportSize) * fraction
    val delta = target - indicator.scrollOffset
    if (abs(delta) <= indicator.viewportSize) {
        scrollBy(delta)
        return
    }

    // 远距离跳转按 Compose 指示器估算的平均行高定位，避免大曲库逐行测量。
    suspend fun jump(
        count: Int,
        columns: Int,
        padding: Int,
        spacing: Int,
        scrollTo: suspend (Int, Int) -> Unit,
    ) {
        if (count == 0) return
        val rows = (count - 1) / columns + 1
        val step = (indicator.contentSize - padding + spacing).toFloat() / rows
        if (step <= 0f) return
        val row = (target / step).toInt().coerceIn(0, rows - 1)
        scrollTo(row * columns, (target - row * step).roundToInt().coerceAtLeast(0))
    }
    when (this) {
        is LazyListState -> layoutInfo.let {
            jump(it.totalItemsCount, 1, it.beforeContentPadding + it.afterContentPadding, it.mainAxisItemSpacing, this::scrollToItem)
        }
        is LazyGridState -> layoutInfo.let {
            jump(it.totalItemsCount, it.maxSpan, it.beforeContentPadding + it.afterContentPadding, it.mainAxisItemSpacing, this::scrollToItem)
        }
        else -> scrollBy(delta)
    }
}
