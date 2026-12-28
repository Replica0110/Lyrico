package com.lonx.lyrico.ui.components.image

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.crop.ImageCropperSheetMiuix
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
class ImageViewerGlassTest {
    @Test
    fun menuAndCropRatioStayInViewerWindow() {
        val image = Bitmap.createBitmap(80, 60, Bitmap.Config.ARGB_8888)
        var crop by mutableStateOf(false)
        var dismissed = false
        withDialogs(UiEngine.MIUIX, content = {
            Dialog(onDismissRequest = { dismissed = true }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                ImageViewerHostMiuix { source ->
                    Box(source.fillMaxSize())
                    ImageViewerHeaderMiuix(
                        title = "Viewer",
                        currentPage = 0,
                        itemCount = 1,
                        enabled = true,
                        actions = listOf(ImageViewerMenuAction("Open crop", LucideIcons.Crop) { crop = true }),
                        previewMenuExpanded = false,
                        onMenuExpandedChange = {},
                        onDismiss = { dismissed = true },
                    )
                    ImageCropperSheetMiuix(
                        show = crop,
                        bitmap = image,
                        title = "Crop",
                        onCrop = {},
                        onDismissRequest = { crop = false },
                        onDismissFinished = {},
                    )
                }
            }
        }) {
            fun rootId(label: String) = generateSequence(findLabel(label)) { it.parent }.last().id

            val viewer = rootId("Viewer")
            click(activity.getString(R.string.cd_more_actions))
            frames()
            assertEquals(viewer, rootId("Open crop"))
            pressBack()
            frames()
            assertFalse("Open crop" in texts())
            assertFalse(dismissed)
            click(activity.getString(R.string.cd_more_actions))
            frames()
            click("Open crop")
            frames()
            val ratio = activity.getString(R.string.label_image_ratio)
            assertEquals(viewer, rootId(ratio))
            click(ratio)
            frames()
            assertEquals(viewer, rootId("16:9"))
            click("16:9")
            frames()
            assertTrue("16:9" in texts())
            assertFalse("4:3" in texts())
            assertTrue(crop)
            assertFalse(dismissed)
            click(ratio)
            frames()
            assertTrue("4:3" in texts())
            pressBack()
            frames()
            assertFalse("4:3" in texts())
            assertTrue(crop)
            assertFalse(dismissed)
            pressBack()
            frames()
            assertFalse(crop)
            assertFalse(dismissed)
            pressBack()
            frames()
            assertTrue(dismissed)
        }
    }
}
