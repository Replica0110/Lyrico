package com.lonx.lyrico.ui.components.dialog

import android.app.Application
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.MiuixTopBarEffect
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.editor.CustomTagInputDialog
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import com.lonx.lyrico.ui.components.fab.ExpandableFabMenu
import com.lonx.lyrico.ui.components.fab.FabIconColors
import com.lonx.lyrico.ui.components.fab.FabMenuItem
import com.lonx.lyrico.ui.components.fab.GlassFabBackdrop
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.input.MiuixDropdownPreference
import com.lonx.lyrico.ui.components.input.MiuixMenuButton
import com.lonx.lyrico.ui.components.lyrics.LyricsOffsetInputDialog
import com.lonx.lyrico.ui.components.scaffold.PageScaffoldMiuix
import com.lonx.lyrico.ui.screens.settings.editing.CleanupRuleInputDialog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28, 35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DialogDismissalTest {
    @Test
    @Config(sdk = [35])
    fun originalTopBarKeepsOrdinaryMenuAndPageKeepsGlass() {
        var selected = false
        withDialogs(UiEngine.MIUIX, content = {
            PageScaffoldMiuix(topBar = {
                MiuixTopAppBar(title = "Library", actions = {
                    assertNull(LocalMiuixBackdrop.current)
                    val item = DropdownItem(text = "By name", onClick = { selected = true })
                    MiuixMenuButton(entry = DropdownEntry(listOf(item))) {
                        Icon(LucideIcons.Sort, "Sort")
                    }
                })
            }) {
                assertTrue(LocalMiuixBackdrop.current != null)
            }
        }) {
            assertEquals(24f, findLabel("Sort").boundsInRoot.width, 0.5f)
            click("Sort")
            frames()
            click("By name")
            frames()
            assertTrue(selected)
            assertFalse("By name" in texts())
        }
    }

    @Test
    @Config(sdk = [35])
    fun glassFabOpensUpwardAndCanDismissAndReopen() {
        var expanded by mutableStateOf(false)
        var menuItemsBottom = 0f
        var selections = 0
        withDialogs(UiEngine.MIUIX, content = {
            GlassFabBackdrop(background = {}, overlay = {
                ExpandableFabMenu(
                    visible = true,
                    expanded = expanded,
                    enabled = true,
                    itemCount = 1,
                    modifier = Modifier.padding(bottom = 160.dp),
                    openUpward = true,
                    onExpandedChange = { expanded = it },
                ) {
                    FabMenuItem(
                        modifier = Modifier.onGloballyPositioned { menuItemsBottom = it.boundsInRoot().bottom },
                        label = "Rename",
                        icon = LucideIcons.Search,
                        iconTint = FabIconColors.indigo,
                    ) {
                        selections++
                        expanded = false
                    }
                }
            })
        }) {
            val trigger = findLabel("Actions").boundsInRoot
            click("Actions")
            frames()
            val buttonBottom = trigger.center.y + 28f
            assertEquals(buttonBottom, menuItemsBottom + GlassPopupDefaults.ContentPaddingVertical.value, 1f)
            pressBack()
            frames()
            assertFalse(expanded)
            click("Actions")
            frames()
            click("Rename")
            frames()
            assertEquals(1, selections)
            assertFalse("Rename" in texts())
        }
    }

    @Test
    @Config(sdk = [35])
    fun glassPreferenceSelectsOnceAndDismisses() {
        var selected by mutableStateOf(0)
        var calls = 0
        withDialogs(UiEngine.MIUIX, content = {
            MiuixDropdownPreference("Choice", listOf("First", "Second"), selected, {
                calls++
                selected = it
            })
        }) {
            click("Choice")
            frames()
            click("Second")
            frames()
            assertEquals(1, selected)
            assertEquals(1, calls)
            assertFalse("First" in texts())
        }
    }

    @Test
    @Config(sdk = [35])
    fun glassMenuClosesAfterSelectionAndCanReopen() {
        var selections = 0
        val appearance = UiAppearanceSettings(miuixTopBar = MiuixTopBarEffect.GLASS_BLUR)
        withDialogs(UiEngine.MIUIX, appearance = appearance, content = {
            PageScaffoldMiuix(topBar = {
                MiuixTopAppBar(title = "Library", actions = {
                    val item = DropdownItem(text = "By name", onClick = { selections++ })
                    MiuixMenuButton(entry = DropdownEntry(listOf(item))) {
                        Icon(LucideIcons.Sort, "Sort")
                    }
                })
            }) {}
        }) {
            assertEquals(28f, findLabel("Sort").boundsInRoot.width, 0.5f)
            repeat(2) {
                click("Sort")
                frames()
                click("By name")
                frames()
                assertFalse("By name" in texts())
                assertEquals(it + 1, selections)
            }
        }
    }

    @Test
    fun miuixEditorDrafts() = checkEditorDrafts(UiEngine.MIUIX)

    @Test
    @Config(sdk = [35])
    fun saltEditorDrafts() = checkEditorDrafts(UiEngine.SALT)

    @Test
    @Config(sdk = [35])
    fun glassEditorDrafts() = checkEditorDrafts(UiEngine.MIUIX, UiAppearanceSettings(miuixTopBar = MiuixTopBarEffect.GLASS))

    private fun checkEditorDrafts(engine: UiEngine, appearance: UiAppearanceSettings = UiAppearanceSettings()) {
        var showTag by mutableStateOf(false)
        var showOffset by mutableStateOf(false)
        withDialogs(engine, appearance = appearance, content = {
            CustomTagInputDialog(
                show = showTag,
                onDismissRequest = { showTag = false },
                onConfirm = { _, _, _ -> error("Cancelled tag was saved") },
            )
            LyricsOffsetInputDialog(
                show = showOffset,
                initialValue = 50,
                onDismiss = { showOffset = false },
                onConfirm = { error("Cancelled offset was saved") },
            )
        }) {
            val cancel = activity.getString(R.string.cancel)
            showTag = true
            frames()
            type("Label", "MY_TAG", "Value")
            click(cancel)
            if (engine == UiEngine.MIUIX) {
                frames(3)
                assertEquals(listOf("Label", "MY_TAG", "Value"), inputs())
            }
            frames()
            showTag = true
            frames()
            assertEquals(listOf("", "", ""), inputs())
            click(cancel)
            frames()

            showOffset = true
            frames()
            click("+")
            type("123")
            click(cancel)
            if (engine == UiEngine.MIUIX) {
                frames(3)
                assertTrue("−" in texts())
                assertEquals(listOf("123"), inputs())
            }
            frames()
            showOffset = true
            frames()
            assertTrue("+" in texts())
            assertEquals(listOf("50"), inputs())
            click(cancel)
            frames()
        }
    }

    @Test
    fun miuixConfirmationKeepsLastVisibleText() {
        var action by mutableStateOf<String?>(null)
        var count by mutableStateOf(3)
        var finished = 0
        withDialogs(UiEngine.MIUIX, content = {
            YesNoDialog(
                show = action != null,
                title = action,
                summary = "$count songs",
                onDismissRequest = {
                    action = null
                    count = 0
                },
                onDismissFinished = { finished++ },
                onConfirm = {},
            )
        }) {
            action = "Remove selection"
            frames()
            count = 5
            frames(4)
            val visible = listOf("Remove selection", "5 songs")
            assertTrue(texts().containsAll(visible))
            click(activity.getString(R.string.cancel))
            assertNull(action)
            frames(3)
            assertTrue(texts().containsAll(visible))
            assertFalse("0 songs" in texts())
            assertEquals(0, finished)
            frames()
            assertTrue(texts().isEmpty())
            assertEquals(1, finished)

            action = "Retry selection"
            count = 2
            frames()
            assertTrue(texts().containsAll(listOf("Retry selection", "2 songs")))
            assertTrue(texts().none { it in visible })
            click(activity.getString(R.string.confirm))
            frames()
            assertEquals(2, finished)
            assertTrue(texts().isEmpty())
        }
    }

    @Test
    fun miuixCleanupRule() = checkCleanupRule(UiEngine.MIUIX)

    @Test
    @Config(sdk = [35])
    fun saltCleanupRule() = checkCleanupRule(UiEngine.SALT)

    private fun checkCleanupRule(engine: UiEngine) {
        var rule by mutableStateOf<String?>(null)
        val attempts = mutableListOf<String>()
        withDialogs(engine, content = {
            CleanupRuleInputDialog(
                show = rule != null,
                title = "Edit rule",
                initialValue = rule.orEmpty(),
                onDismiss = { rule = null },
                onSave = {
                    attempts.add(it)
                    it != "Duplicate"
                },
            )
        }) {
            val error = activity.getString(R.string.invalid_or_duplicate_rule)
            val confirm = activity.getString(R.string.confirm)
            rule = "Composer"
            frames()
            type("Duplicate")
            click(confirm)
            frames(4)
            assertTrue(error in texts())
            assertEquals(listOf("Duplicate"), inputs())
            click(activity.getString(R.string.cancel))
            assertNull(rule)
            if (engine == UiEngine.MIUIX) {
                frames(3)
                assertTrue(error in texts())
                assertEquals(listOf("Duplicate"), inputs())
            }
            frames()
            assertTrue(inputs().isEmpty())

            rule = "Composer"
            frames()
            assertEquals(listOf("Composer"), inputs())
            assertFalse(error in texts())
            type("Producer")
            click(confirm)
            frames()
            assertNull(rule)
            assertTrue(inputs().isEmpty())
            assertEquals(listOf("Duplicate", "Producer"), attempts)
        }
    }
}
