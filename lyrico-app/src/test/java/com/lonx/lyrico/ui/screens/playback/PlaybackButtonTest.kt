package com.lonx.lyrico.ui.screens.playback

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.icons.LucideIcons
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlaybackButtonTest {
    @Test
    fun regularButton() = checkButton(UiEngine.MIUIX, compact = false)

    @Test
    fun compactButton() = checkButton(UiEngine.SALT, compact = true)

    @Test
    fun playbackControlsStayUnfilledWhenGlassIsEnabled() {
        val background = Color(0xFF426089)
        var playing by mutableStateOf(false)
        var compact by mutableStateOf(false)
        withDialogs(UiEngine.MIUIX, appearance = UiAppearanceSettings(miuixGlass = true), content = {
            Row(Modifier.background(background), verticalAlignment = Alignment.CenterVertically) {
                PlaybackIconButton(LucideIcons.LocateFixed, "Follow", Color.White, onClick = {})
                PlaybackButton(
                    playing = playing, label = if (playing) "Pause" else "Play",
                    tint = Color.White, compact = compact, onClick = { playing = !playing },
                )
            }
        }) {
            val root = activity.requireViewById<ViewGroup>(android.R.id.content).getChildAt(0)
            fun checkControl(label: String, size: Int) {
                val node = generateSequence(findLabel(label)) { it.parent }
                    .first { it.config.getOrNull(SemanticsProperties.Role) == Role.Button }
                assertEquals(size, node.size.width)
                assertEquals(size, node.size.height)
                val bounds = node.boundsInRoot
                val sample = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(sample)
                canvas.translate(-bounds.center.x, -bounds.top - 3f)
                root.draw(canvas)
                assertEquals(label, background.toArgb(), sample.getPixel(0, 0))
                sample.recycle()
            }
            checkControl("Follow", 48)
            checkControl("Play", 72)
            click("Play")
            frames()
            assertTrue(playing)
            compact = true
            frames()
            checkControl("Pause", 48)
            click("Pause")
            assertFalse(playing)
        }
    }

    private fun checkButton(engine: UiEngine, compact: Boolean) {
        var playing by mutableStateOf(false)
        withDialogs(engine, content = {
            Box(Modifier.fillMaxSize().background(Color.White), contentAlignment = Alignment.Center) {
                PlaybackButton(
                    playing = playing,
                    label = if (playing) "Pause" else "Play",
                    tint = Color.Black,
                    compact = compact,
                    onClick = { playing = !playing },
                )
            }
        }) {
            val root = activity.requireViewById<ViewGroup>(android.R.id.content)
            val button = nodes().single { it.config.getOrNull(SemanticsProperties.Role) == Role.Button }
            val bounds = button.boundsInRoot
            val size = if (compact) 48 else 72
            assertEquals(size, bounds.width.toInt())
            assertEquals(size, bounds.height.toInt())
            fun frame() = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
                val canvas = Canvas(this)
                canvas.translate(-bounds.left, -bounds.top)
                root.getChildAt(0).draw(canvas)
            }
            val center = size / 2
            val edge = if (compact) 32 else 34
            fun Bitmap.centerInk() = IntArray(size) { 255 - android.graphics.Color.red(getPixel(it, center)) }
            fun IntArray.outlineCount(): Int {
                val threshold = max() / 2
                return (1 until size).count { this[it - 1] <= threshold && this[it] > threshold }
            }
            val play = frame()
            val playInk = play.centerInk()
            // 播放三角形是空心轮廓，中心横截面只有左侧和尖端两处着色。
            assertEquals(2, playInk.outlineCount())
            assertEquals(0, playInk[center])
            assertTrue(playInk[center - (edge * 7f / 24).roundToInt()] > 190)
            assertTrue(playInk[center + edge * 9 / 24] > 190)
            assertEquals(Color.White.toArgb(), play.getPixel(center, 3))
            click("Play")
            frames(4)
            val middle = frame()
            assertFalse(play.sameAs(middle))
            click("Pause")
            frames()
            assertTrue(play.sameAs(frame()))

            fun checkTransition(label: String) {
                click(label)
                var minimum = 255
                repeat(10) {
                    frames(1)
                    val ink = frame().centerInk()
                    minimum = minOf(minimum, ink.max())
                    // 过渡中只绘制一个完整轮廓，不得把播放与暂停叠在一起。
                    // 矢量图在缩放时会对相邻边缘做插值，中心应保留清晰的空隙。
                    assertTrue(ink.contentToString(), ink[center] < ink.max() / 8)
                    assertTrue(ink.contentToString(), ink.outlineCount() in setOf(2, 4))
                    assertTrue(ink.take(center - edge / 2).all { it == 0 })
                    assertTrue(ink.takeLast(center - edge / 2).all { it == 0 })
                }
                assertTrue("Minimum ink = $minimum", minimum in 75..120)
            }
            checkTransition("Play")
            val pause = frame()
            assertFalse(pause.sameAs(middle))
            assertEquals(Color.White.toArgb(), pause.getPixel(center, center))
            val pauseInk = pause.centerInk()
            // 两条竖线均为空心圆角矩形，左右对称。
            assertEquals(4, pauseInk.outlineCount())
            assertEquals(255, pauseInk[center + edge * 2 / 24])
            assertEquals(0, pauseInk[center + edge * 4 / 24])
            assertEquals(255, pauseInk[center + edge * 7 / 24])
            // 偶数宽度的对称轴在两个像素之间。抗锯齿取整允许相差一个色阶。
            for (x in 0 until center) {
                assertTrue(kotlin.math.abs(pauseInk[center - 1 - x] - pauseInk[center + x]) <= 1)
            }
            checkTransition("Pause")
            assertTrue(play.sameAs(frame()))
        }
    }
}
