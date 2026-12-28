package com.lonx.lyrico.ui.components.fab

import android.app.Application
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.lyrics.LyricsOperation
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.lyrics.LyricsOrganizationMenu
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
    fun backClosesLyricsSubmenuBeforeTheBatchMenu() {
        var expanded by mutableStateOf(false)
        var selected: LyricsOperation? = null
        withDialogs(UiEngine.MIUIX, content = {
            GlassFabBackdropMiuix(background = {}) {
                ExpandableFabMenu(
                    visible = true,
                    expanded = expanded,
                    enabled = true,
                    itemCount = 1,
                    onExpandedChange = { expanded = it },
                ) {
                    LyricsOrganizationMenu(onSelect = {
                        selected = it
                        expanded = false
                    }) { open ->
                        FabMenuItem(label = "Organize", icon = LucideIcons.Sort, onClick = open)
                    }
                }
            }
        }) {
            val sort = activity.getString(LyricsOperation.SORT.titleRes)
            click(activity.getString(R.string.cd_more_actions))
            frames()
            click("Organize")
            frames()
            assertTrue(sort in texts())
            pressBack()
            frames()
            assertFalse(sort in texts())
            assertTrue(expanded)
            assertNull(selected)
            click("Organize")
            frames()
            click(sort)
            frames()
            assertEquals(LyricsOperation.SORT, selected)
            assertFalse(expanded)
            assertFalse("Organize" in texts())
        }
    }

    @Test
    fun editorSearchMenuExpandsAboveTheSecondButton() {
        var open by mutableStateOf<Int?>(null)
        withDialogs(UiEngine.MIUIX, content = {
            GlassFabBackdropMiuix(background = {}) {
                listOf(116.dp, 48.dp).forEachIndexed { index, offset ->
                    ExpandableFabMenu(
                        visible = true,
                        expanded = open == index,
                        enabled = true,
                        itemCount = 3,
                        modifier = Modifier.padding(bottom = offset),
                        onExpandedChange = { open = if (it) index else null },
                    ) {
                        repeat(3) { row ->
                            FabMenuItem(label = "Action $index $row", icon = LucideIcons.Pencil) { open = null }
                        }
                    }
                }
            }
        }) {
            val label = activity.getString(R.string.cd_more_actions)
            fun buttons() = nodes().filter {
                label in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
            }.sortedBy { it.boundsInRoot.top }
            val controls = buttons()
            assertEquals(2, controls.size)
            val lowerTop = controls.last().boundsInRoot.top
            click(controls.first())
            frames()
            val lastItem = findLabel("Action 0 2").boundsInRoot
            assertTrue("item=$lastItem, lowerTop=$lowerTop", lastItem.height > 0f && lastItem.bottom < lowerTop)
            // 真实触摸必须落在下方的按钮，不能被搜索菜单的遮罩截走。
            hold(label) {}
            frames()
            assertEquals(1, open)
            assertFalse("Action 0 2" in texts())
            assertTrue("Action 1 2" in texts())
            pressBack()
            frames()
            assertNull(open)
        }
    }

    @Test
    fun disabledBatchButtonIgnoresTapsAndLongGlassMenuScrollsToLastAction() {
        var enabled by mutableStateOf(false)
        var expanded by mutableStateOf(false)
        var selected: Int? = null
        withDialogs(UiEngine.MIUIX, content = {
            GlassFabBackdropMiuix(background = {}) {
                ExpandableFabMenu(
                    visible = true,
                    expanded = expanded,
                    enabled = enabled,
                    itemCount = 12,
                    onExpandedChange = { expanded = it },
                ) {
                    repeat(12) { row ->
                        FabMenuItem(label = "Batch $row", icon = LucideIcons.Pencil) {
                            selected = row
                            expanded = false
                        }
                    }
                }
            }
        }) {
            val label = activity.getString(R.string.cd_more_actions)
            assertTrue(nodes().any { SemanticsProperties.Disabled in it.config })
            hold(label) {}
            frames()
            assertFalse(expanded)
            enabled = true
            frames()
            click(label)
            frames()
            val menu = nodes().single { SemanticsProperties.VerticalScrollAxisRange in it.config }
            assertTrue(menu.config[SemanticsProperties.VerticalScrollAxisRange].maxValue() > 0f)
            assertTrue(menu.config[SemanticsActions.ScrollBy].action!!.invoke(0f, 540f))
            frames()
            assertTrue(findLabel("Batch 11").boundsInRoot.height > 0f)
            click("Batch 11")
            frames()
            assertEquals(11, selected)
            assertFalse(expanded)
        }
    }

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
