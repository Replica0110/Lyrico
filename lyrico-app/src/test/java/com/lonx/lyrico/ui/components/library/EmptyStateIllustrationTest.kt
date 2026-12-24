package com.lonx.lyrico.ui.components.library

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lonx.lyrico.data.settings.ThemeMode
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.library.illustration.LogsIllustration
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.lonx.lyrico.ui.theme.LyricoMiuixTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowChoreographer
import java.time.Duration
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w400dp-h700dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EmptyStateIllustrationTest {
    @Test
    fun navigationKeepsEntrySizeAndOffscreenPageStopsRequestingFrames() {
        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val root = ComposeView(controller.get())
        val clock = BroadcastFrameClock()
        val scope = CoroutineScope(Dispatchers.Main.immediate + clock)
        val recomposer = Recomposer(scope.coroutineContext)
        val page = object : LifecycleOwner {
            override val lifecycle = LifecycleRegistry(this)
        }
        val offscreen = mutableStateOf(false)
        val image = Bitmap.createBitmap(400, 320, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(image)
        var nanos = 0L

        fun frame() {
            Snapshot.sendApplyNotifications()
            shadowOf(Looper.getMainLooper()).idleFor(16, TimeUnit.MILLISECONDS)
            clock.sendFrame(nanos)
            nanos += 16_000_000L
            shadowOf(Looper.getMainLooper()).idle()
            root.measure(
                View.MeasureSpec.makeMeasureSpec(image.width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(image.height, View.MeasureSpec.EXACTLY),
            )
            root.layout(0, 0, image.width, image.height)
            image.eraseColor(0)
            root.draw(canvas)
        }

        fun width() = (0 until image.width).count { image.getPixel(it, image.height / 2) != 0 }

        try {
            scope.launch { recomposer.runRecomposeAndApplyChanges() }
            root.setParentCompositionContext(recomposer)
            controller.get().setContentView(root)
            page.lifecycle.currentState = Lifecycle.State.STARTED
            root.setContent {
                CompositionLocalProvider(LocalUiEngine provides UiEngine.MIUIX, LocalLifecycleOwner provides page) {
                    LyricoMiuixTheme(ThemeMode.LIGHT, null, false) {
                        Box(Modifier.offset(x = if (offscreen.value) 500.dp else 0.dp)) {
                            // 日志只在内部闪动光标，方便独立验证外框是否跳变。
                            LogsIllustration(compact = false)
                        }
                    }
                }
            }

            repeat(8) { frame() }
            val initialWidth = width()
            assertTrue(initialWidth > 0)
            // 导航转场结束才进入 RESUMED，入场动画不能把已展示的插画缩小。
            page.lifecycle.currentState = Lifecycle.State.RESUMED
            repeat(4) {
                frame()
                assertTrue(width() >= initialWidth)
            }
            repeat(36) { frame() }
            val fullWidth = width()
            assertTrue(clock.hasAwaiters)

            page.lifecycle.currentState = Lifecycle.State.STARTED
            repeat(8) { frame() }
            assertFalse(clock.hasAwaiters)
            assertEquals(fullWidth, width())
            page.lifecycle.currentState = Lifecycle.State.RESUMED
            repeat(8) { frame() }
            assertTrue(clock.hasAwaiters)
            assertEquals(fullWidth, width())

            offscreen.value = true
            repeat(8) { frame() }
            assertEquals(0, width())
            assertFalse(clock.hasAwaiters)
            offscreen.value = false
            repeat(8) { frame() }
            assertTrue(clock.hasAwaiters)
            assertEquals(fullWidth, width())
        } finally {
            page.lifecycle.currentState = Lifecycle.State.DESTROYED
            recomposer.cancel()
            scope.cancel()
            image.recycle()
            controller.pause().stop().destroy()
        }
    }
}
