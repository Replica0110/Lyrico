package com.lonx.lyrico.ui.components.sheet

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.MiuixDialog
import com.lonx.lyrico.ui.components.dialog.MiuixDialogButton
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import com.lonx.lyrico.ui.components.effect.LocalMiuixPageBackdrop
import com.lonx.lyrico.ui.components.effect.MiuixPanelBackdrop
import com.lonx.lyrico.ui.components.input.MiuixDropdownPreference
import com.lonx.lyrico.ui.components.tabs.AppTabs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import top.yukonga.miuix.kmp.basic.Text

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MiuixPanelTest {
    @Test
    fun glassDropdownCommitsOnlyTheSelectedOptionAndBackLeavesItsSheetOpen() {
        var selection by mutableIntStateOf(0)
        var changes = 0
        var open by mutableStateOf(true)
        withDialogs(UiEngine.MIUIX, content = {
            MiuixBottomSheet(show = open, onDismissRequest = { open = false }) {
                MiuixSheetCard {
                    MiuixDropdownPreference(
                        title = "Font",
                        items = listOf("Default", "Serif"),
                        selectedIndex = selection,
                        onSelectedIndexChange = {
                            selection = it
                            changes++
                        },
                    )
                }
            }
        }) {
            click("Font")
            frames()
            assertTrue("Serif" in texts())
            pressBack()
            frames()
            assertTrue(open)
            assertFalse("Serif" in texts())
            assertEquals(0, changes)
            click("Font")
            frames()
            click("Serif")
            frames()
            assertEquals(1, selection)
            assertEquals(1, changes)
            assertTrue(open)
            assertFalse("Default" in texts())
        }
    }

    @Test
    fun glassDialogReturnsToSelectedSheetTab() = checkNestedPanels(glass = true)

    @Test
    fun standardDialogReturnsToSelectedSheetTab() = checkNestedPanels(glass = false)

    private fun checkNestedPanels(glass: Boolean) {
        var sheetOpen by mutableStateOf(true)
        var dialogOpen by mutableStateOf(false)
        var sheetDismissals = 0
        var dialogDismissals = 0
        val appearance = UiAppearanceSettings(miuixGlass = glass)
        withDialogs(UiEngine.MIUIX, appearance = appearance, content = {
            val page = LocalMiuixBackdrop.current
            assertEquals(glass, page != null)
            MiuixBottomSheet(
                show = sheetOpen,
                onDismissRequest = { sheetOpen = false },
                onDismissFinished = { sheetDismissals++ },
            ) {
                val sheet = LocalMiuixBackdrop.current
                assertNull(LocalMiuixPageBackdrop.current)
                if (glass) assertSame(page, (sheet as MiuixPanelBackdrop).parent) else assertNull(sheet)
                var tab by remember { mutableIntStateOf(0) }
                AppTabs(listOf("Options", "Sources"), tab, { tab = it })
                if (tab == 1) {
                    MiuixSheetCard {
                        MiuixDialogButton("Edit source", onClick = { dialogOpen = true })
                    }
                }
                MiuixDialog(
                    show = dialogOpen,
                    onDismissRequest = { dialogOpen = false },
                    onDismissFinished = { dialogDismissals++ },
                ) {
                    val dialog = LocalMiuixBackdrop.current
                    assertNull(LocalMiuixPageBackdrop.current)
                    if (glass) assertSame(sheet, (dialog as MiuixPanelBackdrop).parent) else assertNull(dialog)
                    Text("Source details")
                }
            }
        }) {
            click("Sources")
            frames()
            click("Edit source")
            frames()
            assertTrue("Source details" in texts())
            pressBack()
            frames()
            assertFalse("Source details" in texts())
            assertTrue("Edit source" in texts())
            assertEquals(1, dialogDismissals)
            assertEquals(0, sheetDismissals)
            pressBack()
            frames()
            assertEquals(1, sheetDismissals)
            assertTrue(texts().isEmpty())
        }
    }
}
