package com.lonx.lyrico.ui.components.library

import android.app.Application
import android.view.MotionEvent
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.settings.ThemeMode
import com.lonx.lyrico.ui.theme.LyricoMiuixTheme
import com.lonx.lyrico.ui.withComposeHost
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h400dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SelectableLibraryItemTest {
    @Test
    fun fastDiagonalDragScrollsTheListWithoutSelecting() = checkScroll(80f, -60f)

    @Test
    fun fastDownwardDragWithLeftDriftScrollsWithoutSelecting() = checkScroll(-80f, 200f)

    private fun checkScroll(dx: Float, dy: Float) = withComposeHost(360, 400) {
        val list = LazyListState(firstVisibleItemIndex = 5)
        var swipes = 0
        setContent {
            LyricoMiuixTheme(ThemeMode.LIGHT, null, false) {
                LazyColumn(state = list) {
                    items(20) { index ->
                        SelectableLibraryItem(
                            itemKey = index,
                            onClick = { error("Unexpected click") },
                            onSwipeSelection = { swipes++ },
                        ) { Spacer(Modifier.height(64.dp)) }
                    }
                }
            }
        }
        repeat(6) { frame() }
        touch(MotionEvent.ACTION_DOWN, 180f, 200f)
        // 先向左下方轻划，再转为下滑，取消行点击不能截断后续滚动。
        if (dy > 0) touch(MotionEvent.ACTION_MOVE, 170f, 206f)
        touch(MotionEvent.ACTION_MOVE, 180f + dx / 2, 200f + dy / 2)
        touch(MotionEvent.ACTION_MOVE, 180f + dx, 200f + dy)
        touch(MotionEvent.ACTION_UP, 180f + dx, 200f + dy)
        assertEquals(0, swipes)
        val scrolled = (list.firstVisibleItemIndex - 5) * 80 + list.firstVisibleItemScrollOffset
        assertTrue(scrolled * dy < 0)
    }

    @Test
    fun verticalStartStaysLockedAndOnlyDeliberateSwipesSelect() = withComposeHost(360, 400) {
        var swipes = 0
        var clicks = 0
        var longClicks = 0
        var slop = 0f
        setContent {
            LyricoMiuixTheme(ThemeMode.LIGHT, null, false) {
                slop = LocalViewConfiguration.current.touchSlop
                SelectableLibraryItem(
                    itemKey = "song",
                    onClick = { clicks++ },
                    onToggleSelection = { longClicks++ },
                    onSwipeSelection = { swipes++ },
                ) { Spacer(Modifier.height(64.dp)) }
            }
        }
        repeat(6) { frame() }
        fun start() = touch(MotionEvent.ACTION_DOWN, 180f, 40f)
        fun finish(x: Float, y: Float, action: Int = MotionEvent.ACTION_UP) {
            touch(MotionEvent.ACTION_MOVE, x, y)
            touch(action, x, y)
            repeat(30) { frame() }
        }

        // 没有可滚动的父容器时，纵向起手也不能选中或点开歌曲。
        start()
        touch(MotionEvent.ACTION_MOVE, 184f, 10f)
        finish(280f, 10f)
        assertEquals(0, swipes)
        assertEquals(0, clicks)

        // 横向超过点击容差，但方向还不够水平的短斜滑。
        start()
        finish(180f + 1.25f * slop, 40f + 0.75f * slop)
        assertEquals(0, clicks)
        assertEquals(0, swipes)

        start()
        touch(MotionEvent.ACTION_MOVE, 200f, 40f)
        finish(260f, 110f)
        assertEquals(0, swipes)

        start()
        finish(180f + slop + 55f, 40f)
        start()
        finish(80f, 40f, MotionEvent.ACTION_CANCEL)
        assertEquals(0, swipes)

        start()
        finish(260f, 80f)
        assertEquals(1, swipes)
        start()
        finish(100f, 10f)
        assertEquals(2, swipes)
        start()
        finish(180f + slop + 56f, 40f)
        assertEquals(3, swipes)
        assertEquals(0, clicks)
        start()
        finish(180f + slop / 2, 40f + slop / 2)
        assertEquals(1, clicks)
        assertEquals(0, longClicks)
        start()
        repeat(45) { frame() }
        touch(MotionEvent.ACTION_UP, 180f, 40f)
        assertEquals(1, longClicks)
        assertEquals(1, clicks)
    }
}
