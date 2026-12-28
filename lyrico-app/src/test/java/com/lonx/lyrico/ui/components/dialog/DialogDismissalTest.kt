package com.lonx.lyrico.ui.components.dialog

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.editor.CustomTagInputDialog
import com.lonx.lyrico.ui.components.lyrics.LyricsOffsetInputDialog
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28, 35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DialogDismissalTest {
    @Test
    fun miuixEditorDrafts() = checkEditorDrafts(UiEngine.MIUIX)

    @Test
    @Config(sdk = [35])
    fun standardMiuixEditorDrafts() = checkEditorDrafts(UiEngine.MIUIX, UiAppearanceSettings(miuixGlass = false))

    @Test
    @Config(sdk = [35])
    fun saltEditorDrafts() = checkEditorDrafts(UiEngine.SALT)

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
