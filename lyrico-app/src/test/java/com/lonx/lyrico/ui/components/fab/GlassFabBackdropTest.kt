package com.lonx.lyrico.ui.components.fab

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import com.lonx.lyrico.ui.components.icons.LucideIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GlassFabBackdropTest {
    @Test
    fun selectionSamplesOnlyItsOwnPageAndBackClosesTheMenuFirst() {
        for (glass in listOf(false, true)) {
            var selecting by mutableStateOf(false)
            var expanded by mutableStateOf(false)
            var pages = 0
            withDialogs(UiEngine.MIUIX, appearance = UiAppearanceSettings(miuixGlass = glass), content = {
                GlassFabBackdropMiuix(enabled = selecting, background = {
                    assertNull(LocalGlassFabSurfaceMiuix.current)
                    remember { ++pages }
                }) {
                    val source = LocalGlassFabSurfaceMiuix.current
                    assertEquals(glass && selecting, source != null)
                    if (source != null) assertNotSame(LocalMiuixBackdrop.current, source)
                    ExpandableFabMenu(
                        visible = selecting,
                        expanded = expanded,
                        enabled = true,
                        itemCount = 1,
                        onExpandedChange = { expanded = it },
                    ) {
                        FabMenuItem(label = "Edit", icon = LucideIcons.Pencil) { expanded = false }
                    }
                }
            }) {
                selecting = true
                frames()
                click(activity.getString(R.string.cd_more_actions))
                frames()
                assertTrue("Edit" in texts())
                pressBack()
                frames()
                assertFalse(expanded)
                assertTrue(selecting)
                selecting = false
                frames()
                assertEquals(1, pages)
            }
        }
    }
}
