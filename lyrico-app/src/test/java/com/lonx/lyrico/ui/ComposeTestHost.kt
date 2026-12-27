package com.lonx.lyrico.ui

import android.graphics.Canvas
import android.os.Looper
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.getAllSemanticsNodes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import java.util.concurrent.TimeUnit

/** Robolectric 的主线程与 Compose 动画时钟分别推进，布局使用测试指定的像素尺寸。 */
internal class ComposeTestHost(
    val activity: ComponentActivity,
    private val width: Int,
    private val height: Int,
    private val frameMillis: Long,
) {
    val root = ComposeView(activity)
    val clock = BroadcastFrameClock()
    val scope = CoroutineScope(Dispatchers.Main.immediate + clock)
    private var nanos = 0L
    private var downTime = 0L

    fun setContent(content: @Composable () -> Unit) {
        root.setContent(content)
        activity.setContentView(root)
    }

    fun frame(canvas: Canvas? = null) {
        val main = shadowOf(Looper.getMainLooper())
        Snapshot.sendApplyNotifications()
        main.idleFor(16, TimeUnit.MILLISECONDS)
        clock.sendFrame(nanos)
        nanos += TimeUnit.MILLISECONDS.toNanos(frameMillis)
        main.idle()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, width, height)
        if (canvas != null) root.draw(canvas) else viewRoot.measureAndLayoutForTest()
    }

    fun touch(action: Int, x: Float, y: Float, canvas: Canvas? = null) {
        val now = SystemClock.uptimeMillis()
        if (action == MotionEvent.ACTION_DOWN) downTime = now
        val event = MotionEvent.obtain(downTime, now, action, x, y, 0)
        try {
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            root.dispatchTouchEvent(event)
        } finally {
            event.recycle()
        }
        frame(canvas)
    }

    private val viewRoot get() = root.getChildAt(0) as ViewRootForTest

    fun nodes() = viewRoot.semanticsOwner.getAllSemanticsNodes(mergingEnabled = false)
}

internal fun withComposeHost(
    width: Int,
    height: Int,
    frameMillis: Long = 16,
    test: ComposeTestHost.() -> Unit,
) {
    val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
    val host = ComposeTestHost(controller.get(), width, height, frameMillis)
    val recomposer = Recomposer(host.scope.coroutineContext)
    try {
        host.scope.launch { recomposer.runRecomposeAndApplyChanges() }
        host.root.setParentCompositionContext(recomposer)
        host.test()
    } finally {
        host.root.disposeComposition()
        recomposer.cancel()
        host.scope.cancel()
        controller.pause().stop().destroy()
    }
}
