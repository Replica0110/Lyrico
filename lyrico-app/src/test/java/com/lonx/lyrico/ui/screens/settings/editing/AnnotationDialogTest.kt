package com.lonx.lyrico.ui.screens.settings.editing

import android.app.Application
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import com.lonx.lyrico.R
import com.lonx.lyrico.data.lyrics.InstalledDictionary
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.phonetics.PhoneticLanguage
import com.lonx.lyrico.ui.components.dialog.DialogTestHost
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.lyrics.ReadingOverrides
import com.lonx.lyrico.ui.screens.settings.SettingsValueDialog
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
class AnnotationDialogTest {
    @Test
    @Config(sdk = [28, 35])
    fun miuixReadingDialog() = checkReadings(UiEngine.MIUIX)

    @Test
    @Config(sdk = [28, 35])
    fun miuixValueDialog() = checkValue(UiEngine.MIUIX)

    @Test
    fun saltReadingDialog() = checkReadings(UiEngine.SALT)

    @Test
    fun saltValueDialog() = checkValue(UiEngine.SALT)

    @Test
    @Config(sdk = [28, 35])
    fun miuixDictionaryDelete() = checkDictionaryDelete(UiEngine.MIUIX)

    @Test
    fun saltDictionaryDelete() = checkDictionaryDelete(UiEngine.SALT)

    private fun checkDictionaryDelete(engine: UiEngine) {
        val language = PhoneticLanguage.JAPANESE
        var dictionary by mutableStateOf<InstalledDictionary?>(null)
        val deleted = mutableListOf<PhoneticLanguage>()
        withDialogs(engine, content = {
            DictionaryInfoSheet(dictionary, onDismiss = { dictionary = null }, onDelete = deleted::add)
        }) {
            val remove = activity.getString(R.string.annotation_remove)
            val warning = activity.getString(R.string.annotation_delete_summary)
            dictionary = InstalledDictionary(language, "2026", "License", 512L, "LPD2", 36)
            frames()
            click(remove)
            frames()
            assertTrue(warning in texts())
            click(activity.getString(R.string.cancel))
            frames()
            assertTrue(remove in texts())
            assertFalse(warning in texts())
            assertTrue(deleted.isEmpty())

            click(remove)
            frames()
            click(activity.getString(R.string.common_delete))
            assertEquals(listOf(language), deleted)
            if (engine == UiEngine.MIUIX) {
                frames(3)
                assertTrue(warning in texts())
                assertTrue(remove in texts())
            }
            frames(60)
            assertFalse(warning in texts())
            assertFalse(remove in texts())
        }
    }

    private fun checkReadings(engine: UiEngine) {
        var readings by mutableStateOf(emptyMap<String, String>())
        val changes = mutableListOf<Map<String, String>>()
        withDialogs(engine, content = {
            Column {
                ReadingOverrides(
                    language = PhoneticLanguage.JAPANESE,
                    readings = readings,
                    songOnly = true,
                    onChange = {
                        readings = it
                        changes.add(it)
                    },
                ) { add -> BasicText("New", Modifier.clickable(onClick = add)) }
            }
        }) {
            val add = activity.getString(R.string.annotation_add_reading)
            click("New")
            frames()
            type("空", "そら")
            close(R.string.cancel, add)
            assertTrue(changes.isEmpty())

            click("New")
            frames()
            assertEquals(listOf("", ""), inputs())
            type("海", "うみ")
            close(R.string.confirm, add)
            assertEquals(listOf(mapOf("海" to "うみ")), changes)

            click("New")
            frames()
            type("海", "うみ")
            assertTrue(activity.getString(R.string.duplicate_item) in texts())
            close(R.string.cancel, add)
            assertEquals(1, changes.size)

            val pair = activity.getString(R.string.annotation_reading_pair, "海", "うみ")
            click(pair)
            frames()
            assertEquals(listOf("海", "うみ"), inputs())
            close(button = null, title = activity.getString(R.string.annotation_edit_reading))
            assertEquals(1, changes.size)

            click("${activity.getString(R.string.common_delete)} $pair")
            frames()
            close(R.string.common_delete, activity.getString(R.string.annotation_delete_reading), summary = "海")
            assertEquals(listOf(mapOf("海" to "うみ"), emptyMap()), changes)
        }
    }

    private fun checkValue(engine: UiEngine) {
        var show by mutableStateOf(false)
        var initial by mutableStateOf("")
        var dismissed = 0
        val saved = mutableListOf<String>()
        val title = "Download dictionary"
        withDialogs(engine, content = {
            SettingsValueDialog(
                show = show,
                title = title,
                initialValue = initial,
                hint = "URL",
                invalidMessage = "Invalid URL",
                keyboardType = KeyboardType.Uri,
                parseValue = { input -> input.takeIf { it.startsWith("https://") } },
                onDismiss = {
                    dismissed++
                    show = false
                },
                onSave = { saved.add(it) },
            )
        }) {
            show = true
            frames()
            type("https://example.org/first")
            initial = "https://example.org/refreshed"
            frames(4)
            assertEquals(listOf("https://example.org/first"), inputs())
            close(R.string.cancel, title)
            assertEquals(1, dismissed)
            assertTrue(saved.isEmpty())

            show = true
            frames()
            assertEquals(listOf(initial), inputs())
            val url = "https://example.org/second"
            type(url)
            close(R.string.confirm, title)
            assertEquals(listOf(url), saved)
            assertEquals(2, dismissed)
        }
    }

    private fun DialogTestHost.close(button: Int?, title: String, summary: String? = null) {
        val before = inputs()
        val duplicate = activity.getString(R.string.duplicate_item)
        val hadDuplicate = duplicate in texts()
        assertTrue("Missing $title before dismissal", title in texts())
        if (button != null) {
            click(activity.getString(button))
        } else {
            pressBack()
        }
        // Miuix keeps both OverlayDialog and WindowDialog composed until their exit finishes.
        if (engine == UiEngine.MIUIX) {
            frames(3)
            assertTrue("Removed $title before the exit finished", title in texts())
            assertEquals(before, inputs())
            if (summary != null) assertTrue(summary in texts())
            assertEquals(hadDuplicate, duplicate in texts())
        }
        frames()
        assertFalse("Still showing $title after dismissal", title in texts())
        assertTrue(inputs().isEmpty())
    }
}
