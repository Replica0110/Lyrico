package com.lonx.lyrico.ui.components.bar

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.MotionEvent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.settings.ThemeMode
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.lonx.lyrico.ui.theme.LyricoMiuixTheme
import com.lonx.lyrico.ui.theme.LyricoSaltTheme
import com.lonx.lyrico.ui.withComposeHost
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowChoreographer
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w400dp-h700dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PageScrollBarTest {
    @Test
    fun miuixDragsListThumb() = checkDrag(UiEngine.MIUIX, LazyListState())

    @Test
    fun miuixDragsGridThumb() = checkDrag(UiEngine.MIUIX, LazyGridState())

    @Test
    fun saltDragsListThumb() = checkDrag(UiEngine.SALT, LazyListState())

    @Test
    fun saltDragsGridThumb() = checkDrag(UiEngine.SALT, LazyGridState())

    private fun checkDrag(engine: UiEngine, state: ScrollableState) {
        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        val bitmap = Bitmap.createBitmap(784, 1280, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val padding = PaddingValues(top = 96.dp, bottom = 96.dp, end = 32.dp)
        var reportedOffset = 0
        val rows = mutableIntStateOf(10_000)
        var clicks = 0
        var trackBounds = androidx.compose.ui.geometry.Rect.Zero
        try {
            withComposeHost(width = bitmap.width, height = bitmap.height) {
                setContent {
                    CompositionLocalProvider(LocalUiEngine provides engine) {
                        val content: @Composable () -> Unit = {
                            Box(Modifier.fillMaxSize()) {
                                val item = Modifier.fillMaxWidth().height(64.dp).clickable { clicks++ }
                                when (state) {
                                    is LazyListState -> LazyColumn(Modifier.fillMaxSize(), state) {
                                        items(rows.intValue) { Box(item) }
                                    }
                                    is LazyGridState -> LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxSize(), state) {
                                        items(rows.intValue * 2) { Box(item) }
                                    }
                                }
                                PageScrollBar(
                                    state = state,
                                    contentPadding = padding,
                                    modifier = Modifier.align(Alignment.CenterEnd)
                                        .onGloballyPositioned { trackBounds = it.boundsInRoot() },
                                    onScroll = { reportedOffset = it },
                                )
                            }
                        }
                        when (engine) {
                            UiEngine.MIUIX -> LyricoMiuixTheme(ThemeMode.LIGHT, null, false, content)
                            UiEngine.SALT -> LyricoSaltTheme(ThemeMode.DARK, Color.Blue, false, ripple(), content)
                        }
                    }
                }
                repeat(5) { frame(canvas) }
                state.dispatchRawDelta(256f)
                repeat(4) { frame(canvas) }
                val indicator = checkNotNull(state.scrollIndicatorState)
                val before = indicator.scrollOffset
                val density = root.resources.displayMetrics.density
                val top = padding.calculateTopPadding().value * density
                val height = root.height - top - padding.calculateBottomPadding().value * density
                // 长列表的滑块会按最小高度显示，按住顶栏下方的滑块拖到后半段。
                val startY = top + 18f * density
                val x = root.width - (32 + 8) * density
                assertTrue("Scrollbar was not laid out: $trackBounds", trackBounds.width > 0f)
                fun drag(action: Int, y: Float) = touch(action, x, y, canvas)
                // 上一个滚动仍在收尾时取消拖动，挂起的定位不应在释放互斥锁后执行。
                val release = CompletableDeferred<Unit>()
                scope.launch {
                    state.scroll {
                        try {
                            awaitCancellation()
                        } finally {
                            withContext(NonCancellable) { release.await() }
                        }
                    }
                }
                try {
                    drag(MotionEvent.ACTION_DOWN, startY)
                    drag(MotionEvent.ACTION_MOVE, startY + height / 3f)
                    drag(MotionEvent.ACTION_CANCEL, startY + height / 3f)
                } finally {
                    release.complete(Unit)
                }
                repeat(3) { frame(canvas) }
                assertEquals(before, indicator.scrollOffset)
                assertEquals(0, reportedOffset)
                drag(MotionEvent.ACTION_DOWN, startY)
                repeat(8) { drag(MotionEvent.ACTION_MOVE, startY + height * (it + 1) / 12f) }
                drag(MotionEvent.ACTION_UP, startY + height * 2f / 3f)
                repeat(3) { frame(canvas) }
                assertTrue(
                    "$engine ${state.javaClass.simpleName} drag=($x, $startY), offset=$before -> ${indicator.scrollOffset}",
                    indicator.scrollOffset > indicator.contentSize / 2,
                )
                assertTrue("Missing drag callback", reportedOffset > indicator.contentSize / 2)
                // 筛选后不足一屏，原滑块位置应当能直接点击列表项。
                rows.intValue = 4
                repeat(4) { frame(canvas) }
                drag(MotionEvent.ACTION_DOWN, startY)
                drag(MotionEvent.ACTION_UP, startY)
                assertEquals(1, clicks)
            }
        } finally {
            bitmap.recycle()
        }
    }
}
