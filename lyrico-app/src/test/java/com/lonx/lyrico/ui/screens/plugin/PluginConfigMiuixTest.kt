package com.lonx.lyrico.ui.screens.plugin

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import com.lonx.lyrico.R
import com.lonx.lyrico.data.plugin.PluginConfigField
import com.lonx.lyrico.data.plugin.PluginConfigFieldType
import com.lonx.lyrico.data.plugin.PluginConfigOption
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import com.lonx.lyrico.ui.components.effect.LocalMiuixPageBackdrop
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PluginConfigMiuixTest {
    private val originalFontScale = RuntimeEnvironment.getFontScale()

    @After
    fun restoreFontScale() {
        if (RuntimeEnvironment.getFontScale() != originalFontScale) RuntimeEnvironment.setFontScale(originalFontScale)
    }

    @Test
    fun glassDropdownWrapsArtworkSizesAndSummariesBeforeSelection() {
        val small = PluginConfigOption("sv", "StreetVoice default (200 × 200)", "Crop the cover to a square thumbnail")
        val large = PluginConfigOption("large", "StreetVoice default (600 × 600)")
        val field = PluginConfigField(
            key = "cover_size",
            title = "Artwork size",
            type = PluginConfigFieldType.DROPDOWN,
            options = listOf(PluginConfigOption("original", "Original"), small, large),
        )
        for (scale in listOf(1f, 1.4f)) {
            RuntimeEnvironment.setFontScale(scale)
            var value by mutableStateOf("original")
            val changes = mutableListOf<String>()
            withDialogs(UiEngine.MIUIX, content = {
                check(LocalMiuixBackdrop.current != null)
                PluginConfigFormItemMiuix(field, value, error = null) {
                    value = it
                    changes += it
                }
            }) {
                click(field.title)
                frames()
                for (label in listOf(small.label, large.label, small.summary)) {
                    val results = mutableListOf<TextLayoutResult>()
                    assertTrue(findLabel(label).config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results))
                    val layout = results.single()
                    assertEquals(scale, layout.layoutInput.density.fontScale, 0.01f)
                    assertTrue(label, layout.lineCount > 1)
                    assertFalse(label, layout.hasVisualOverflow)
                    assertFalse(label, layout.isLineEllipsized(layout.lineCount - 1))
                }
                click(small.summary)
                frames()
                assertEquals(listOf(small.value), changes)
                assertFalse(small.summary in texts())
                assertTrue(small.label in texts())
                click(field.title)
                frames()
                assertTrue(generateSequence(findLabel(small.summary)) { it.parent }.any {
                    it.config.getOrNull(SemanticsProperties.Selected) == true
                })
                click(large.label)
                frames()
                assertEquals(listOf(small.value, large.value), changes)
                assertFalse(small.label in texts())
                assertTrue(large.label in texts())
            }
        }
    }

    @Test
    fun passwordKeepsSelectionAndDraftWhenGlassChanges() {
        val field = PluginConfigField(key = "token", title = "Token", type = PluginConfigFieldType.PASSWORD)
        var value by mutableStateOf("test")
        var glass by mutableStateOf(true)
        withDialogs(UiEngine.MIUIX, content = {
            CompositionLocalProvider(
                LocalMiuixBackdrop provides if (glass) LocalMiuixBackdrop.current else null,
                LocalMiuixPageBackdrop provides if (glass) LocalMiuixPageBackdrop.current else null,
            ) {
                PluginConfigFormItemMiuix(field, value, error = null) { value = it }
            }
        }) {
            fun input() = nodes().single { SemanticsActions.SetText in it.config }
            val id = input().id
            assertEquals(listOf("••••"), inputs())
            val show = findLabel(activity.getString(R.string.password_show))
            assertTrue(generateSequence(show) { it.parent }.any {
                it.config.getOrNull(SemanticsProperties.Role) == Role.Button
            })
            click(show)
            frames()
            assertEquals(listOf(value), inputs())
            type("edited")
            assertTrue(input().config[SemanticsActions.SetSelection].action!!.invoke(1, 4, false))
            frames(4)
            glass = false
            frames()
            assertEquals(id, input().id)
            assertEquals(TextRange(1, 4), input().config[SemanticsProperties.TextSelectionRange])
            click(activity.getString(R.string.password_hide))
            frames()
            assertEquals(listOf("••••••"), inputs())
            assertEquals("edited", value)
        }
    }

    @Test
    fun numericFieldFiltersBeforeUpdatingDraft() {
        val field = PluginConfigField(key = "count", title = "Count", type = PluginConfigFieldType.NUMBER)
        var value by mutableStateOf("")
        withDialogs(UiEngine.MIUIX, content = {
            PluginConfigFormItemMiuix(field, value, error = null) { value = it }
        }) {
            val input = nodes().single { SemanticsActions.SetText in it.config }
            assertTrue(input.config[SemanticsActions.SetText].action!!.invoke(AnnotatedString("4a2")))
            frames()
            assertEquals("42", value)
            assertEquals(listOf("42"), inputs())
        }
    }
}
