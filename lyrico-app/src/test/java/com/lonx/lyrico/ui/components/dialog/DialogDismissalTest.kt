package com.lonx.lyrico.ui.components.dialog

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.TextRule
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.editor.CustomTagInputDialog
import com.lonx.lyrico.ui.components.lyrics.LyricsOffsetInputDialog
import com.lonx.lyrico.ui.screens.settings.RuleGroup
import com.lonx.lyrico.ui.screens.settings.SettingsPage
import com.lonx.lyrico.ui.screens.settings.ruleSection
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

    @Test
    @Config(sdk = [35])
    fun shortSeparatorsHaveAnIndependentEditTarget() {
        for (engine in UiEngine.entries) {
            val group = RuleGroup.Separators
            var rules by mutableStateOf(group.defaults)
            withDialogs(engine, content = {
                SettingsPage(engine, initialized = true, onBack = {}) {
                    ruleSection(group, rules) { rules = it.applyTo(rules) }
                }
            }) {
                hold("/") {}
                frames()
                assertEquals(engine.name, listOf("/"), inputs())
                type(" + ")
                click(activity.getString(R.string.confirm))
                frames()
                assertEquals(" + ", rules.first().value)
                assertTrue(rules.first().enabled)
                hold("feat.") {}
                frames()
                assertEquals(listOf(" feat. "), inputs())
                click(activity.getString(R.string.cancel))
                frames()
                resetRules(group)
                assertEquals(group.defaults, rules)
            }
        }
    }

    @Test
    @Config(sdk = [35])
    fun emptyRuleGroupCanAddDirectlyAndCancelAReset() {
        for (engine in UiEngine.entries) {
            val group = RuleGroup.LyricsCleanup
            var rules by mutableStateOf(emptyList<TextRule>())
            withDialogs(engine, content = {
                SettingsPage(engine, initialized = true, onBack = {}) {
                    ruleSection(group, rules) { rules = it.applyTo(rules) }
                }
            }) {
                val heading = findLabel(activity.getString(group.add.section.title)).boundsInRoot
                val hint = findLabel(activity.getString(R.string.non_lyrics_cleanup_rules_hint)).boundsInRoot
                val add = activity.getString(group.add.title)
                val reset = activity.getString(group.reset.title)
                val empty = findLabel(activity.getString(R.string.rule_group_empty)).boundsInRoot
                val actions = listOf(reset, activity.getString(group.delete.title), add).map { findLabel(it).boundsInRoot }
                assertTrue(heading.bottom <= hint.top)
                assertTrue(hint.right <= actions.first().left)
                assertTrue(actions.zipWithNext().all { (left, right) -> left.right <= right.left })
                assertTrue(actions.all { it.top >= heading.bottom && it.bottom <= empty.top })
                hold(add) {}
                frames()
                assertTrue(activity.getString(group.add.title) in texts())
                assertEquals(listOf(""), inputs())
                type("Publisher:")
                click(activity.getString(R.string.confirm))
                frames()
                assertEquals("Publisher:", rules.single().value)
                hold(reset) {}
                frames()
                click(activity.getString(R.string.cancel))
                frames()
                assertEquals("Publisher:", rules.single().value)
                resetRules(group)
                assertEquals(group.defaults, rules)
            }
        }
    }

    @Test
    @Config(sdk = [35])
    fun builtinNoSplitArtistsCanBeDisabledEditedDeletedAndRestored() {
        for (engine in UiEngine.entries) {
            val group = RuleGroup.NoSplitArtists
            val artist = group.defaults.first()
            var rules by mutableStateOf(group.defaults)
            withDialogs(engine, content = {
                SettingsPage(engine, initialized = true, onBack = {}) {
                    ruleSection(group, rules) { rules = it.applyTo(rules) }
                }
            }) {
                toggleRule(artist.value)
                hold(artist.value) {}
                frames()
                assertEquals(listOf(artist.value), inputs())
                type("A & B")
                click(activity.getString(R.string.confirm))
                frames()
                assertEquals(artist.copy(value = "A & B", enabled = false), rules.first())
                val delete = activity.getString(R.string.common_delete)
                hold(activity.getString(group.delete.title)) {}
                frames()
                hold("A & B") {}
                frames()
                assertTrue(inputs().isEmpty())
                assertEquals(artist.copy(value = "A & B", enabled = false), rules.first())
                click(delete)
                frames()
                assertTrue(activity.getString(R.string.artist_split_delete_rule_message, "A & B") in texts())
                click(delete)
                frames()
                assertEquals(group.defaults.drop(1), rules)
                resetRules(group)
                assertEquals(group.defaults, rules)
            }
        }
    }

    private fun DialogTestHost.resetRules(group: RuleGroup) {
        val reset = activity.getString(group.reset.title)
        click(reset)
        frames()
        val title = activity.getString(group.add.section.title)
        assertTrue(activity.getString(R.string.rule_group_reset_message, title) in texts())
        click(reset)
        frames()
    }

    private fun DialogTestHost.toggleRule(label: String) {
        val checkbox = nodes().single {
            label in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
        }
        click(checkbox)
        frames()
    }

    private fun checkCleanupRule(engine: UiEngine) {
        val original = TextRule("Composer")
        val duplicate = TextRule("Duplicate", enabled = false)
        var rules by mutableStateOf(listOf(original, duplicate))
        val group = RuleGroup.LyricsCleanup
        withDialogs(engine, content = {
            SettingsPage(engine, initialized = true, onBack = {}) {
                ruleSection(group, rules) { rules = it.applyTo(rules) }
            }
        }) {
            val error = activity.getString(R.string.invalid_or_duplicate_rule)
            val confirm = activity.getString(R.string.confirm)
            click("Composer")
            frames()
            type("Duplicate")
            click(confirm)
            frames(4)
            assertTrue(error in texts())
            assertEquals(listOf("Duplicate"), inputs())
            click(activity.getString(R.string.cancel))
            assertEquals(listOf(original, duplicate), rules)
            if (engine == UiEngine.MIUIX) {
                frames(3)
                assertTrue(error in texts())
                assertEquals(listOf("Duplicate"), inputs())
                assertTrue(activity.getString(R.string.edit_non_lyrics_cleanup_rule) in texts())
            }
            frames()
            assertTrue(inputs().isEmpty())

            toggleRule("Composer")
            assertFalse(rules.first().enabled)
            assertTrue(inputs().isEmpty())
            click("Composer")
            frames()
            assertEquals(listOf("Composer"), inputs())
            assertFalse(error in texts())
            type("Producer")
            click(confirm)
            frames()
            assertTrue(inputs().isEmpty())
            assertEquals(listOf(original.copy(value = "Producer", enabled = false), duplicate), rules)

            val delete = activity.getString(R.string.common_delete)
            val startDelete = activity.getString(group.delete.title)
            val cancel = activity.getString(R.string.cancel)
            click(startDelete)
            frames()
            assertTrue(activity.getString(R.string.rule_delete_hint) in texts())
            click("Producer")
            frames()
            assertTrue(inputs().isEmpty())
            click(delete)
            frames()
            assertTrue(activity.getString(R.string.non_lyrics_cleanup_delete_rule_message, "Producer") in texts())
            click(cancel)
            frames()
            assertTrue(activity.getString(R.string.rule_delete_selected, 1) in texts())
            click(cancel)
            frames()
            assertEquals(listOf(original.copy(value = "Producer", enabled = false), duplicate), rules)

            toggleRule("Duplicate")
            click(startDelete)
            frames()
            hold("Producer") {}
            frames()
            hold("Duplicate") {}
            frames()
            assertTrue(activity.getString(R.string.rule_delete_selected, 2) in texts())
            assertEquals(listOf(false, true), rules.map { it.enabled })
            pressBack()
            frames()
            assertTrue(activity.getString(R.string.non_lyrics_cleanup_rules_hint) in texts())
            assertEquals(listOf(false, true), rules.map { it.enabled })

            click(startDelete)
            frames()
            click("Producer")
            frames()
            click("Duplicate")
            frames()
            click(delete)
            frames()
            assertTrue(activity.getString(R.string.delete_cleanup_rules_message, 2) in texts())
            click(delete)
            frames()
            assertTrue(rules.isEmpty())
            assertTrue(activity.getString(R.string.rule_group_empty) in texts())
        }
    }
}
