package com.lonx.lyrico.ui.components.message

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

internal val LocalMessageWindows = staticCompositionLocalOf<SnapshotStateList<Any>?> { null }

internal val LocalMessageTopBars = staticCompositionLocalOf<SnapshotStateMap<Any, Dp>?> { null }

/** Several bars can coexist during navigation or while paging. Remove each with its owner. */
@Composable
internal fun MessageTopBarInset(bottom: Dp) {
    val bars = LocalMessageTopBars.current ?: return
    val token = remember { Any() }
    DisposableEffect(bars, token, bottom) {
        bars[token] = bottom
        onDispose { bars.remove(token) }
    }
}

/** Measure the whole bar including its system insets and any search or tab rows. */
@Composable
internal fun Modifier.messageTopBar(): Modifier {
    var height by remember { mutableIntStateOf(0) }
    MessageTopBarInset(with(LocalDensity.current) { height.toDp() })
    return onSizeChanged { height = it.height }
}

@Composable
internal fun messageTopInset(): Dp {
    val density = LocalDensity.current
    val safeTop = with(density) { WindowInsets.safeDrawing.getTop(this).toDp() }
    val bottom = LocalMessageTopBars.current?.values?.maxOrNull() ?: 0.dp
    return if (bottom > safeTop) bottom else safeTop + 56.dp
}

/** A dialog owns a separate Android window. Only the front window renders the activity's queue. */
@OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)
@Composable
internal fun TopMessageDialogLayer() {
    val windows = LocalMessageWindows.current ?: return
    val token = remember { Any() }
    DisposableEffect(windows, token) {
        windows.add(token)
        onDispose { windows.remove(token) }
    }
    val messages = LocalTopMessages.current
    if (windows.lastOrNull() !== token || messages.visible.isEmpty()) return
    // Position the window itself below the bar so the empty inset never intercepts a tap.
    val top = messageTopInset()
    val density = LocalDensity.current
    val topPx = with(density) { top.roundToPx() }
    val bottom = with(density) { WindowInsets.safeDrawing.getBottom(this).toDp() }
    val available = (LocalWindowInfo.current.containerDpSize.height - top - bottom).coerceAtLeast(0.dp)
    Popup(
        popupPositionProvider = remember(topPx) { TopCenterInWindow(topPx) },
        properties = PopupProperties(focusable = false, dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        TopMessageOverlay(messages, Modifier.heightIn(max = available))
    }
}

private class TopCenterInWindow(private val top: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ) = IntOffset((windowSize.width - popupContentSize.width) / 2, top)
}
