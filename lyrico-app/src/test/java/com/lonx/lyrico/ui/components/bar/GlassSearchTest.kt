package com.lonx.lyrico.ui.components.bar

import android.app.Application
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.MiuixTopBarEffect
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.search.SearchSourceTabStyle
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.tabs.SourcePillTab
import com.lonx.lyrico.ui.components.tabs.SourcePillTabRow
import com.lonx.lyrico.ui.screens.search.SearchResultsMiuixShell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GlassSearchTest {
    @Test
    fun querySurvivesSourceChangesAndClearsWithoutSubmitting() {
        val query = TextFieldState("Prefilled")
        var submitted = ""
        var selected by mutableStateOf(0)
        var style by mutableStateOf(SearchSourceTabStyle.TEXT_ONLY)
        var count by mutableStateOf(2)
        val appearance = UiAppearanceSettings(miuixTopBar = MiuixTopBarEffect.GLASS_BLUR)
        withDialogs(UiEngine.MIUIX, appearance = appearance, content = {
            SearchResultsMiuixShell(
                title = "Search",
                scrollBehavior = rememberPageScrollBehavior { selected > 0 },
                onBack = {},
                onOpenLyricsSettings = null,
                searchField = {
                    SearchBar(query, modifier = it, actions = {
                        SearchSubmitButtonMiuix { submitted = query.text.toString() }
                    })
                },
                sourceTabs = {
                    SourcePillTabRow(
                        List(count) { SourcePillTab("Tab $it", imageVector = LucideIcons.Search) },
                        selected, style, { selected = it },
                    )
                },
            ) {}
        }) {
            click("Tab 1")
            frames()
            assertEquals(1, selected)
            assertEquals(listOf("Prefilled"), inputs())
            count = 10
            frames()
            for (mode in SearchSourceTabStyle.entries) {
                style = mode
                selected = 9
                frames()
                assertTrue(findLabel("Tab 9").boundsInRoot.width > 0f)
                selected = 0
                frames()
                assertTrue(findLabel("Tab 0").boundsInRoot.width > 0f)
            }
            click(activity.getString(R.string.action_clear_search))
            frames()
            assertEquals(listOf(""), inputs())
            assertEquals("", submitted)
            type("Edited")
            click(activity.getString(R.string.action_search))
            assertEquals("Edited", submitted)
        }
    }
}
