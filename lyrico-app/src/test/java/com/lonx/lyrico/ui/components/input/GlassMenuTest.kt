package com.lonx.lyrico.ui.components.input

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.MiuixTopBarEffect
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarContainer
import com.lonx.lyrico.ui.components.bar.rememberMiuixTopBarBackdrop
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.editor.EditorIconAction
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.sheet.MiuixBottomSheet
import com.lonx.lyrico.ui.components.song.SongListItemActions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GlassMenuTest {
    @Test
    fun inlineActionsKeepRowBackgroundAndOpenTheirOwnMenus() {
        val rowColor = Color(0xFF426089)
        var songClicks = 0
        var folderClicks = 0
        var enabled by mutableStateOf(true)
        withDialogs(UiEngine.MIUIX, content = {
            check(LocalMiuixBackdrop.current != null)
            Row(Modifier.background(rowColor)) {
                SongListItemActions(false, false, {}, { songClicks++ })
                MiuixMenuButton(
                    entry = DropdownEntry(listOf(DropdownItem(text = "Rename", onClick = { folderClicks++ }))),
                    enabled = enabled,
                ) { Icon(LucideIcons.EllipsisVertical, "Folder") }
                EditorIconAction(LucideIcons.EllipsisVertical, "Field", {})
            }
        }) {
            val more = activity.getString(R.string.cd_more_actions)
            val root = activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0)
            val image = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
            root.draw(Canvas(image))
            for ((label, size) in listOf(more to 40, "Folder" to 40, "Field" to 24)) {
                val button = generateSequence(findLabel(label)) { it.parent }.first { SemanticsActions.OnClick in it.config }
                val bounds = button.boundsInRoot
                assertEquals(size, bounds.width.toInt())
                // 三点图标两侧应与整行同色，避免再次出现圆形底板。
                val sample = image.getPixel(bounds.left.toInt() + size / 4, bounds.center.y.toInt())
                assertEquals(label, rowColor.toArgb(), sample)
            }
            image.recycle()
            hold(more) {}
            assertEquals(1, songClicks)
            hold("Folder") {}
            frames()
            click("Rename")
            frames()
            assertEquals(1, folderClicks)
            assertFalse("Rename" in texts())
            enabled = false
            frames()
            hold("Folder") {}
            frames()
            assertFalse("Rename" in texts())
        }
    }

    @Test
    fun disabledInlineMenuOnlyDimsOnGlass() {
        for (glass in listOf(false, true)) {
            withDialogs(UiEngine.MIUIX, appearance = UiAppearanceSettings(miuixGlass = glass), content = {
                MiuixMenuButton(
                    entry = DropdownEntry(listOf(DropdownItem(text = "Rename"))),
                    modifier = Modifier.background(Color.White),
                    enabled = false,
                ) { Icon(LucideIcons.EllipsisVertical, "Folder", tint = Color.Black) }
            }) {
                val icon = findLabel("Folder")
                assertTrue(generateSequence(icon) { it.parent }.any { SemanticsProperties.Disabled in it.config })
                val center = icon.boundsInRoot.center
                val sample = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(sample)
                canvas.translate(-center.x, -center.y)
                activity.requireViewById<ViewGroup>(android.R.id.content).getChildAt(0).draw(canvas)
                val pixel = sample.getPixel(0, 0)
                sample.recycle()
                if (glass) assertTrue(pixel != Color.Black.toArgb() && pixel != Color.White.toArgb())
                else assertEquals(Color.Black.toArgb(), pixel)
                hold("Folder") {}
                frames()
                assertFalse("Rename" in texts())
            }
        }
    }

    @Test
    fun groupedTopBarMenuUpdatesWhileOpenAndBackClosesOnlyTheMenu() {
        for (bar in listOf(MiuixTopBarEffect.STANDARD, MiuixTopBarEffect.GLASS_BLUR)) {
            var ascending by mutableStateOf(false)
            var enabled by mutableStateOf(true)
            var backCount = 0
            withDialogs(UiEngine.MIUIX, appearance = UiAppearanceSettings(miuixTopBar = bar), content = {
                BackHandler { backCount++ }
                MiuixTopBarContainer(rememberMiuixTopBarBackdrop()) {
                    MiuixTopAppBar(
                        title = "Albums",
                        actions = {
                            MiuixMenuButton(
                                enabled = enabled,
                                entries = listOf(
                                    DropdownEntry(listOf(DropdownItem(text = "Columns", enabled = false))),
                                    DropdownEntry(listOf(DropdownItem(
                                        text = "Sort",
                                        summary = if (ascending) "Ascending" else "Descending",
                                        onClick = { ascending = !ascending },
                                    ))),
                                ),
                            ) { Text("More") }
                        },
                    )
                }
            }) {
                click("More")
                frames()
                assertTrue("Descending" in texts())
                assertTrue(generateSequence(findLabel("Columns")) { it.parent }.any {
                    SemanticsProperties.Disabled in it.config
                })
                click("Sort")
                frames()
                assertTrue("Ascending" in texts())
                pressBack()
                frames()
                assertFalse("Sort" in texts())
                assertEquals(0, backCount)
                click("More")
                frames()
                assertTrue("Ascending" in texts())
                enabled = false
                frames()
                assertFalse("Sort" in texts())
                pressBack()
                assertEquals(1, backCount)
            }
        }
    }

    @Test
    fun changingGlassModeDoesNotReopenOrLeaveThePreviousMenuBlockingInput() {
        var glass by mutableStateOf(false)
        withDialogs(UiEngine.MIUIX, content = {
            val backdrop = LocalMiuixBackdrop.current
            CompositionLocalProvider(LocalMiuixBackdrop provides if (glass) backdrop else null) {
                MiuixMenuButton(entry = DropdownEntry(listOf(DropdownItem(text = "Action")))) {
                    Text("More")
                }
            }
        }) {
            for (next in listOf(true, false)) {
                hold("More") {}
                frames()
                assertTrue("Action" in texts())
                glass = next
                frames()
                assertFalse("Action" in texts())
            }
            hold("More") {}
            frames()
            assertTrue("Action" in texts())
        }
    }

    @Test
    fun preferencePreservesCustomValueAndOptionSummaryInsideSheet() {
        var open by mutableStateOf(true)
        var changes = 0
        withDialogs(UiEngine.MIUIX, content = {
            MiuixBottomSheet(show = open, onDismissRequest = { open = false }) {
                MiuixDropdownPreference(
                    title = "Target",
                    entry = DropdownEntry(listOf(
                        DropdownItem(text = "Custom", selected = true),
                        DropdownItem(text = "Preset", summary = "Recommended", onClick = { changes++ }),
                    )),
                    valueText = "-17 LUFS",
                )
            }
        }) {
            assertTrue("-17 LUFS" in texts())
            click("Target")
            frames()
            assertTrue("Recommended" in texts())
            pressBack()
            frames()
            assertTrue(open)
            assertEquals(0, changes)
            assertFalse("Preset" in texts())
            click("Target")
            frames()
            click("Preset")
            frames()
            assertTrue(open)
            assertFalse("Preset" in texts())
            assertEquals(1, changes)
        }
    }

    @Test
    fun listPopupCanReopenDuringExitAndFinishesOnlyAfterFinalDismissal() {
        var open by mutableStateOf(false)
        var offset by mutableStateOf(24.dp)
        var selections = 0
        var exits = 0
        withDialogs(UiEngine.MIUIX, content = {
            Box(Modifier.offset(y = offset)) {
                Text("Open", modifier = Modifier.clickable { open = true })
                MiuixListPopup(
                    show = open,
                    items = listOf(DropdownItem(text = "Choice", onClick = { selections++ })),
                    onDismissRequest = { open = false },
                    onDismissFinished = { exits++ },
                )
            }
        }) {
            click("Open")
            frames()
            val initialTop = findLabel("Choice").boundsInRoot.top
            offset = 104.dp
            frames()
            assertEquals(80f, findLabel("Choice").boundsInRoot.top - initialTop, 1f)
            open = false
            frames(2)
            hold("Open") {}
            frames()
            assertTrue("Choice" in texts())
            assertEquals(0, exits)
            click("Choice")
            frames()
            assertFalse("Choice" in texts())
            assertEquals(1, selections)
            assertEquals(1, exits)
            hold("Open") {}
            frames()
            assertTrue("Choice" in texts())
        }
    }
}
