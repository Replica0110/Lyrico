package com.lonx.lyrico.ui.components.message

import android.view.View
import android.view.ViewGroup
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.findViewTreeViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.findViewTreeSavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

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
    val target = if (bottom > safeTop) bottom else safeTop + 56.dp
    val inset by animateDpAsState(target, tween(200), label = "MessageTopInset")
    return inset
}

/** A dialog owns a separate Android window. Only the front window renders the activity's queue. */
@Composable
internal fun TopMessageDialogLayer() {
    val windows = LocalMessageWindows.current ?: return
    val view = LocalView.current
    val layout = view.parent as? View ?: return
    val window = (layout as? DialogWindowProvider)?.window ?: return
    val token = remember { Any() }
    DisposableEffect(windows, token) {
        windows.add(token)
        onDispose { windows.remove(token) }
    }
    if (windows.lastOrNull() !== token) return
    if (LocalMessageRows.current.isEmpty()) return
    // Render above the sheet in its own dialog. A separate wrap-content popup would
    // move horizontally whenever the window manager animates a change in width.
    val parent = rememberCompositionContext()
    DisposableEffect(window, parent) {
        val content = requireNotNull(window.findViewById<ViewGroup>(android.R.id.content))
        val overlay = ComposeView(view.context).apply {
            // Compose elevates DialogLayout. Match its Z so this last child draws and receives taps above it.
            z = layout.z
            outlineProvider = null
            setParentCompositionContext(parent)
            setViewTreeLifecycleOwner(view.findViewTreeLifecycleOwner())
            setViewTreeViewModelStoreOwner(view.findViewTreeViewModelStoreOwner())
            setViewTreeSavedStateRegistryOwner(view.findViewTreeSavedStateRegistryOwner())
            setContent { TopMessageOverlay() }
        }
        content.addView(overlay, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        onDispose {
            overlay.visibility = View.GONE
            overlay.disposeComposition()
            // Dialog teardown may be iterating this same parent's children.
            content.post { content.removeView(overlay) }
        }
    }
}
