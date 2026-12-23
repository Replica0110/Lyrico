package com.lonx.lyrico.ui.screens.library

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.ripple
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.ThemeMode
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.lonx.lyrico.ui.theme.LyricoMiuixTheme
import com.lonx.lyrico.ui.theme.LyricoSaltTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowChoreographer
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.Duration
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w400dp-h700dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LibraryPullToRefreshTest {
    @Test
    fun miuixClosesOnlyOnce() = LibraryTab.entries.forEach { checkPull(UiEngine.MIUIX, it) }

    @Test
    fun saltKeepsContentInPlace() = LibraryTab.entries.forEach { checkPull(UiEngine.SALT, it) }

    private fun checkPull(engine: UiEngine, tab: LibraryTab) {
        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val root = ComposeView(controller.get())
        val clock = BroadcastFrameClock()
        val scope = CoroutineScope(Dispatchers.Main.immediate + clock)
        val recomposer = Recomposer(scope.coroutineContext)
        val request = Job()
        val refreshing = mutableStateOf(false)
        var requests = 0
        var offset = -1f
        val bitmap = Bitmap.createBitmap(784, 1280, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        var nanos = 0L

        fun frame() {
            Snapshot.sendApplyNotifications()
            shadowOf(Looper.getMainLooper()).idleFor(16, TimeUnit.MILLISECONDS)
            clock.sendFrame(nanos)
            nanos += 16_000_000L
            shadowOf(Looper.getMainLooper()).idle()
            root.measure(
                View.MeasureSpec.makeMeasureSpec(784, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(1280, View.MeasureSpec.EXACTLY),
            )
            root.layout(0, 0, 784, 1280)
            root.draw(canvas)
        }

        try {
            scope.launch { recomposer.runRecomposeAndApplyChanges() }
            root.setParentCompositionContext(recomposer)
            controller.get().setContentView(root)
            root.setContent {
                CompositionLocalProvider(LocalUiEngine provides engine) {
                    LyricoMiuixTheme(ThemeMode.LIGHT, null, false) {
                        LyricoSaltTheme(ThemeMode.LIGHT, MiuixTheme.colorScheme.primary, false, ripple()) {
                            val appearance = when (engine) {
                                UiEngine.MIUIX -> LibraryPageContentMiuix(rememberPageScrollBehavior())
                                UiEngine.SALT -> LibraryPageContentSalt
                            }
                            appearance.Refresh(
                                isRefreshing = refreshing.value,
                                onRefresh = {
                                    requests++
                                    request
                                },
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = if (tab == LibraryTab.Albums) 12.dp else 0.dp),
                            ) {
                                val modifier = appearance.scrollModifier().fillMaxSize()
                                    .onGloballyPositioned { offset = it.positionInRoot().y }
                                val effect = appearance.overscrollEffect()
                                if (tab == LibraryTab.Songs) {
                                    LazyColumn(modifier, overscrollEffect = effect) {
                                        items(60) { Box(Modifier.height(70.dp)) }
                                    }
                                } else {
                                    LazyVerticalGrid(GridCells.Fixed(3), modifier, overscrollEffect = effect) {
                                        items(60) { Box(Modifier.height(100.dp)) }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            repeat(8) { frame() }
            val down = SystemClock.uptimeMillis()
            fun touch(action: Int, y: Float) {
                val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, 360f, y, 0)
                event.source = InputDevice.SOURCE_TOUCHSCREEN
                root.dispatchTouchEvent(event)
                event.recycle()
                frame()
            }
            touch(MotionEvent.ACTION_DOWN, 150f)
            repeat(17) { touch(MotionEvent.ACTION_MOVE, 195f + it * 40f) }
            touch(MotionEvent.ACTION_UP, 840f)

            // 入队通知晚三帧，扫描结束后还要等列表查询返回。
            val offsets = mutableListOf<Float>()
            val messages = mutableSetOf<String>()
            val owner = (root.getChildAt(0) as ViewRootForTest).semanticsOwner
            repeat(120) {
                if (requests > 0) {
                    when (offsets.size) {
                        3 -> refreshing.value = true
                        25 -> request.complete()
                        32 -> refreshing.value = false
                    }
                    offsets += offset
                }
                frame()
                if (engine == UiEngine.MIUIX && offsets.size in 33..65) {
                    for (node in owner.getAllSemanticsNodes(mergingEnabled = false)) {
                        node.config.getOrNull(SemanticsProperties.Text)?.forEach { messages += it.text }
                    }
                }
            }
            val message = "$engine $tab $offsets"
            assertEquals(message, 1, requests)
            assertTrue(message, offsets.size > 48)
            assertEquals(message, 0f, offset, 1f)
            if (engine == UiEngine.MIUIX) {
                val complete = root.context.getString(R.string.refresh_complete)
                assertTrue("$tab $messages", complete in messages)
                assertTrue(message, offsets.take(32).all { it > 0f })
                assertTrue(message, offsets.zipWithNext().all { (a, b) -> b <= a })
            } else {
                assertTrue(message, offsets.all { it == 0f })
            }
        } finally {
            bitmap.recycle()
            request.cancel()
            recomposer.cancel()
            scope.cancel()
            controller.pause().stop().destroy()
        }
    }
}
