package com.lonx.lyrico.ui.components.lyrics

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.lonx.lyrico.data.lyrics.LyricsLineTrack
import com.lonx.lyrico.data.lyrics.normalizedLyricsLineOrder
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun LyricsLineOrderBottomSheetContent(
    lineOrder: List<LyricsLineTrack>,
    visibleTracks: List<LyricsLineTrack>,
    onLineOrderChange: (List<LyricsLineTrack>) -> Unit
) {
    var currentVisibleOrder by remember(lineOrder, visibleTracks) {
        mutableStateOf(lineOrder.normalizedLyricsLineOrder().filter { it in visibleTracks })
    }
    // Pointer-input callbacks can outlive recomposition while dragging the same row again.
    val saveOrder by rememberUpdatedState {
        onLineOrderChange(mergeVisibleOrder(lineOrder, currentVisibleOrder))
    }
    val lazyListState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        currentVisibleOrder = currentVisibleOrder.toMutableList().apply {
            add(to.index, removeAt(from.index))
        }
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    when (LocalUiEngine.current) {
        UiEngine.SALT -> LyricsLineOrderBottomSheetContentSalt(
            lineOrder = currentVisibleOrder,
            listState = lazyListState,
            reorderableState = reorderableState,
            onDragStarted = { haptic.performHapticFeedback(HapticFeedbackType.LongPress) },
            onDragStopped = { saveOrder() },
        )
        UiEngine.MIUIX -> LyricsLineOrderBottomSheetContentMiuix(
            lineOrder = currentVisibleOrder,
            listState = lazyListState,
            reorderableState = reorderableState,
            onDragStarted = { haptic.performHapticFeedback(HapticFeedbackType.LongPress) },
            onDragStopped = { saveOrder() },
        )
    }
}

private fun mergeVisibleOrder(
    fullOrder: List<LyricsLineTrack>,
    visibleOrder: List<LyricsLineTrack>
): List<LyricsLineTrack> {
    val pendingVisible = ArrayDeque(visibleOrder)
    val visibleSet = visibleOrder.toSet()
    val merged = fullOrder.normalizedLyricsLineOrder().map { track ->
        if (track in visibleSet) pendingVisible.removeFirst() else track
    }
    return (merged + pendingVisible).normalizedLyricsLineOrder()
}
