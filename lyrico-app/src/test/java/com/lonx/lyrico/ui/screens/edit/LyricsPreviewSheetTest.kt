package com.lonx.lyrico.ui.screens.edit

import android.app.Application
import android.view.ViewGroup
import androidx.compose.ui.platform.ViewRootForTest
import androidx.core.view.descendants
import org.robolectric.shadows.ShadowDialog
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.withDialogs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LyricsPreviewSheetTest {
    @Test
    @Config(sdk = [28, 35])
    fun miuixPreview() = checkPreview(UiEngine.MIUIX)

    @Test
    fun saltPreview() = checkPreview(UiEngine.SALT)

    private fun checkPreview(engine: UiEngine) {
        var open by mutableStateOf(false)
        var copied = ""
        val raw = """
            [00:01.00]First
            [00:05.00]<00:05.00>Second <00:06.00>line<00:07.00>
            [00:05.00]Reading
            [00:05.00]Translation text
            [00:10.00]Last
        """.trimIndent()
        withDialogs(engine, content = {
            LyricsPreviewSheet(
                show = open,
                raw = raw,
                onDismissRequest = { open = false },
                onCopyLyrics = { copied = it },
            )
        }) {
            // 歌词解析在后台线程执行，不受测试的 Compose 帧时钟控制。
            fun awaitText(expected: String) {
                val start = System.nanoTime()
                do {
                    frames(3)
                    ShadowDialog.getShownDialogs().filter { it.isShowing }.forEach { dialog ->
                        (dialog.window!!.decorView as ViewGroup).descendants.filterIsInstance<ViewRootForTest>()
                            .forEach { it.measureAndLayoutForTest() }
                    }
                    if (texts().any { expected in it }) return
                } while (System.nanoTime() - start < TimeUnit.SECONDS.toNanos(5))
                fail("Expected $expected in ${texts()}")
            }
            open = true
            frames()
            awaitText("Translation text")
            click(activity.getString(R.string.translation))
            frames(8)
            val expected = "First\nSecond line\nReading\nLast"
            awaitText(expected)
            click(activity.getString(R.string.action_copy_lyrics))
            assertEquals(expected, copied)
            open = false
            frames()
            open = true
            frames()
            awaitText("Reading")
            assertTrue(texts().none { "Translation text" in it })
            open = false
            frames()
        }
    }
}
