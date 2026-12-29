package com.lonx.lyrico.ui.screens.search

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import com.lonx.lyrico.data.metadata.MetadataFieldTarget
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.DialogTestHost
import com.lonx.lyrico.ui.components.dialog.withDialogs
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
class SearchResultApplyMiuixTest {
    private fun DialogTestHost.checkbox() = nodes().single { SemanticsProperties.ToggleableState in it.config }

    @Test
    fun fieldRowAndCheckboxShareAvailabilityAndSelection() {
        val target = MetadataFieldTarget.TITLE
        var option by mutableStateOf(SearchResultApplyOption(target, "Track", enabled = false))
        var selection by mutableStateOf(emptySet<MetadataFieldTarget>())
        withDialogs(UiEngine.MIUIX, content = {
            SearchResultApplyDataPageMiuix(listOf(option), selection) { selection = it }
        }) {
            assertTrue(SemanticsProperties.Disabled in checkbox().config)
            assertTrue(generateSequence(findLabel("Track")) { it.parent }.any { SemanticsProperties.Disabled in it.config })
            hold("Track") {}
            frames()
            assertTrue(selection.isEmpty())

            option = option.copy(enabled = true)
            frames()
            assertFalse(SemanticsProperties.Disabled in checkbox().config)
            hold("Track") {}
            frames()
            assertEquals(setOf(target), selection)
            assertEquals(ToggleableState.On, checkbox().config[SemanticsProperties.ToggleableState])
            click(checkbox())
            frames()
            assertTrue(selection.isEmpty())
        }
    }

    @Test
    fun unavailableLyricsCannotAppearChecked() {
        var option by mutableStateOf<SearchResultApplyOption?>(null)
        var selected by mutableStateOf(true)
        withDialogs(UiEngine.MIUIX, content = {
            SearchResultApplyLyricsPageMiuix(
                option, selected, null, LyricsUiState(), "Loading", "Failed",
                onSelectedChange = { selected = it }, onOpenLyricsConfig = {}, onCopyLyrics = {},
            )
        }) {
            assertTrue(SemanticsProperties.Disabled in checkbox().config)
            assertEquals(ToggleableState.Off, checkbox().config[SemanticsProperties.ToggleableState])
            option = SearchResultApplyOption(MetadataFieldTarget.LYRICS, "Lyrics")
            frames()
            assertFalse(SemanticsProperties.Disabled in checkbox().config)
            assertEquals(ToggleableState.On, checkbox().config[SemanticsProperties.ToggleableState])
            click(checkbox())
            assertFalse(selected)
        }
    }
}
