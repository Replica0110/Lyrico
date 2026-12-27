package com.lonx.lyrico.ui.screens.playback

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.core.view.descendants
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.withDialogs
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
            val button = root.descendants.filterIsInstance<ViewRootForTest>().single()
                .semanticsOwner.getAllSemanticsNodes(mergingEnabled = false)
                .single { it.config.getOrNull(SemanticsProperties.Role) == Role.Button }
            val bounds = button.boundsInRoot
            val size = if (compact) 48 else 72
            assertEquals(size, bounds.width.toInt())
            assertEquals(size, bounds.height.toInt())
            fun frame() = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
                val canvas = Canvas(this)
                canvas.translate(-bounds.left, -bounds.top)
                root.getChildAt(0).draw(canvas)
            }
            fun Bitmap.assertInk(x: Int, y: Int) {
                val pixel = Color(getPixel(x, y))
                // 软件光栅化的覆盖率舍入最多容许每通道 1 个色阶。
                assertTrue("Pixel ($x, $y) = $pixel", pixel.alpha == 1f &&
                    maxOf(pixel.red, pixel.green, pixel.blue) <= 1f / 255f)
            }
            val center = size / 2
            val play = frame()
            for (y in center - 4..center + 4) {
                for (x in center - 2..center + 2) play.assertInk(x, y)
            }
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
                    val image = frame()
                    fun ink(x: Int) = 255 - android.graphics.Color.red(image.getPixel(center + x, center))
                    val opacity = ink(-size / 8)
                    minimum = minOf(minimum, opacity)
                    assertEquals(opacity, ink(size / 8))
                    if (ink(0) == 0) {
                        // 双竖条之间保持透空，无三角叠影。
                        for (x in -size / 24..size / 24) assertEquals(0, ink(x))
                    } else {
                        // 播放三角中心到右端连续且均匀，不应被分割或遮挡。
                        for (x in -size / 8..size / 5) assertEquals(opacity, ink(x))
                    }
                }
                assertTrue("Minimum ink = $minimum", minimum in 75..120)
            }
            checkTransition("Play")
            val pause = frame()
            assertFalse(pause.sameAs(middle))
            assertEquals(Color.White.toArgb(), pause.getPixel(center, center))
            pause.assertInk(center - size / 8, center)
            pause.assertInk(center + size / 8, center)
            checkTransition("Pause")
            assertTrue(play.sameAs(frame()))
        }
    }
}
