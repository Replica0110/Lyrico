package com.lonx.lyrico.ui.components.effect

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w400dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MiuixPanelBackdropTest {
    @Test
    fun menuCrossingPanelEdgeSamplesDimmedPageAndPanel() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val root = ComposeView(controller.get())
        val bitmap = Bitmap.createBitmap(400, 800, Bitmap.Config.ARGB_8888)
        val scrim = mutableStateOf(Color.Black.copy(alpha = 0.2f))
        var menu: LayoutCoordinates? = null
        try {
            root.setContent {
                val page = rememberLayerBackdrop(backgroundColor = Color.White)
                val panel = rememberMiuixPanelBackdrop(page)
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().layerBackdrop(page))
                    Box(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(300.dp)
                            .then(panel.capture(scrim)).background(Color.Blue)
                    )
                    // 洋红色底暴露采样缺口，直接检查模糊之前的输入。
                    Box(
                        Modifier.align(Alignment.Center).size(200.dp, 400.dp).clipToBounds()
                            .background(Color.Magenta).onGloballyPositioned { menu = it }
                            .drawBehind {
                                assertSame(page.backdropCoordinates, panel.backdropCoordinates)
                                with(panel) { drawBackdrop(this@drawBehind, menu) }
                            }
                    )
                }
            }
            controller.get().setContentView(root)
            root.measure(
                View.MeasureSpec.makeMeasureSpec(bitmap.width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(bitmap.height, View.MeasureSpec.EXACTLY),
            )
            root.layout(0, 0, bitmap.width, bitmap.height)
            val canvas = Canvas(bitmap)
            root.draw(canvas)
            assertEquals(Color(0xFFCCCCCC).toArgb(), bitmap.getPixel(200, 210))
            assertEquals(Color.Blue.toArgb(), bitmap.getPixel(200, 550))

            scrim.value = Color.Transparent
            root.draw(canvas)
            assertEquals(Color.White.toArgb(), bitmap.getPixel(200, 210))
            assertEquals(Color.Blue.toArgb(), bitmap.getPixel(200, 550))
        } finally {
            controller.pause().stop().destroy()
            bitmap.recycle()
        }
    }
}
