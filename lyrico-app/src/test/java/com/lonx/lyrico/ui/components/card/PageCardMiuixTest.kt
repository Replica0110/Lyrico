package com.lonx.lyrico.ui.components.card

import android.app.Application
import android.graphics.RenderNode
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.settings.ThemeMode
import com.lonx.lyrico.ui.components.bar.SearchBar
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import com.lonx.lyrico.ui.components.effect.LocalMiuixPageBackdrop
import com.lonx.lyrico.ui.components.preference.SettingsItemsMiuix
import com.lonx.lyrico.ui.theme.LyricoMiuixTheme
import com.lonx.lyrico.ui.withComposeHost
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import top.yukonga.miuix.kmp.blur.Backdrop

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PageCardMiuixTest {
    @Test
    fun groupsAndInlineSearchSampleOnlyTheBackgroundAndListRowsDoNotSample() = withComposeHost(360, 800) {
        val background = CountingBackdrop()
        val pageContent = CountingBackdrop()
        var group by mutableStateOf(true)
        var search by mutableStateOf(false)
        var glass by mutableStateOf(true)
        setContent {
            LyricoMiuixTheme(ThemeMode.LIGHT, null, false) {
                CompositionLocalProvider(
                    LocalMiuixPageBackdrop provides if (glass) background else null,
                    LocalMiuixBackdrop provides pageContent,
                ) {
                    if (search) {
                        SearchBar(rememberTextFieldState())
                    } else if (group) {
                        SettingsItemsMiuix.Group { Box(Modifier.size(100.dp)) }
                    } else {
                        MiuixListCard(Modifier.size(100.dp), color = Color.Red) {}
                    }
                }
            }
        }

        // Miuix 的圆角遮罩使用 RuntimeShader，需将绘制命令录制到硬件画布。
        val layer = RenderNode("PageCard")
        fun drawFrames() = repeat(3) {
            val canvas = layer.beginRecording(360, 800)
            try {
                frame(canvas)
            } finally {
                layer.endRecording()
            }
        }
        drawFrames()
        assertTrue(background.draws > 0)
        assertEquals(0, pageContent.draws)

        val groupDraws = background.draws
        search = true
        drawFrames()
        assertTrue(background.draws > groupDraws)
        assertEquals(0, pageContent.draws)

        val searchDraws = background.draws
        search = false
        group = false
        drawFrames()
        assertEquals(searchDraws, background.draws)
        assertEquals(0, pageContent.draws)

        glass = false
        group = true
        drawFrames()
        assertEquals(searchDraws, background.draws)
        assertEquals(0, pageContent.draws)
    }

    private class CountingBackdrop : Backdrop {
        override val isCoordinatesDependent = false
        var draws = 0

        override fun DrawScope.drawBackdrop(
            density: Density,
            coordinates: LayoutCoordinates?,
            layerBlock: (GraphicsLayerScope.() -> Unit)?,
            downscaleFactor: Float,
        ) {
            draws++
            drawRect(Color.White)
        }
    }
}
