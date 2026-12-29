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
            val circleRadius = (if (compact) 40 else 56) / 2
            val glyphEdge = if (compact) 20 else 26
            // 圆形容器填充为黑色，内部实心图标为白色。
            fun Bitmap.circleMask() = IntArray(size) { 255 - android.graphics.Color.red(getPixel(it, center)) }
            fun Bitmap.glyphMask() = IntArray(size) { android.graphics.Color.red(getPixel(it, center)) }
            val play = frame()
            val playCircle = play.circleMask()
            val playGlyph = play.glyphMask()
            // 圆形边界外为背景色，圆内中央有实心白色播放三角形。
            assertEquals(Color.White.toArgb(), play.getPixel(center, 3))
            assertTrue(playCircle[center - circleRadius + 2] > 200)
            assertTrue(playCircle[center + circleRadius - 3] > 200)
            assertTrue(playGlyph[center] > 180)
            click("Play")
            frames(4)
            val middle = frame()
            assertFalse(play.sameAs(middle))
            click("Pause")
            frames()
            assertTrue(play.sameAs(frame()))

            fun checkTransition(label: String) {
                click(label)
                var minGlyphDelta = 255
                val ringMargin = center - circleRadius + 3
                val glyphMargin = center - glyphEdge / 2 - 2
                repeat(10) {
                    frames(1)
                    val glyph = frame().glyphMask()
                    minGlyphDelta = minOf(minGlyphDelta, glyph.slice(ringMargin until size - ringMargin).max())
                    assertTrue(glyph.slice(ringMargin until glyphMargin).all { it == 0 })
                    assertTrue(glyph.slice(size - glyphMargin until size - ringMargin).all { it == 0 })
                }
                assertTrue("Minimum glyph brightness = $minGlyphDelta", minGlyphDelta in 75..135)
            }
            checkTransition("Play")
            val pause = frame()
            assertFalse(pause.sameAs(middle))
            val pauseGlyph = pause.glyphMask()
            // 暂停图标两条实心竖线左右对称，正中心为圆形底色（黑色 -> 0）。
            assertEquals(0, pauseGlyph[center])
            assertTrue(pauseGlyph[center - glyphEdge * 4 / 24] > 200)
            assertTrue(pauseGlyph[center + glyphEdge * 4 / 24] > 200)
            for (x in 0 until center) {
                assertTrue(kotlin.math.abs(pauseGlyph[center - 1 - x] - pauseGlyph[center + x]) <= 2)
            }
            checkTransition("Pause")
            assertTrue(play.sameAs(frame()))
        }
    }
}
