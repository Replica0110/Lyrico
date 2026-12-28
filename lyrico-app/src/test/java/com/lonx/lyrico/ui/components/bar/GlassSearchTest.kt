package com.lonx.lyrico.ui.components.bar

import android.app.Application
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.MiuixTopBarEffect
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.search.SearchSourceTabStyle
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.effect.LocalFloatingSearchSurfaceMiuix
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.tabs.SourcePillTab
import com.lonx.lyrico.ui.components.tabs.SourcePillTabRow
import com.lonx.lyrico.ui.screens.search.OnlineSearchMiuix
import com.lonx.lyrico.ui.screens.search.SearchSubmitButtonMiuix
import org.junit.Assert.assertEquals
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
class GlassSearchTest {
    @Test
    fun searchGlassFollowsMasterSwitchEvenWithStandardTitleBar() {
        for (enabled in listOf(false, true)) {
            var sampled: Boolean? = null
            val appearance = UiAppearanceSettings(miuixGlass = enabled, miuixTopBar = MiuixTopBarEffect.STANDARD)
            val query = TextFieldState("Search")
            withDialogs(UiEngine.MIUIX, appearance = appearance, content = {
                OnlineSearchMiuix(
                    title = "Search",
                    scrollBehavior = rememberPageScrollBehavior(),
                    onBack = {},
                    searchField = { modifier ->
                        val surface = LocalFloatingSearchSurfaceMiuix.current
                        SideEffect { sampled = surface?.backdrop != null }
                        SearchBar(query, modifier = modifier)
                    },
                    sourceTabs = {},
                ) {}
            }) {
                assertEquals(enabled, sampled)
                assertEquals(listOf("Search"), inputs())
            }
        }
    }

    @Test
    fun querySurvivesSourceChangesAndClearsWithoutSubmitting() {
        val query = TextFieldState("Prefilled")
        var submitted: String? = null
        var selected by mutableStateOf(0)
        var style by mutableStateOf(SearchSourceTabStyle.TEXT_ONLY)
        var count by mutableStateOf(2)
        val appearance = UiAppearanceSettings(miuixTopBar = MiuixTopBarEffect.GLASS_BLUR)
        withDialogs(UiEngine.MIUIX, appearance = appearance, content = {
            OnlineSearchMiuix(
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
                val last = findLabel("Tab 9").boundsInRoot
                assertTrue("mode=$mode, last=$last", last.width > 0f)
                selected = 0
                frames()
                val first = findLabel("Tab 0").boundsInRoot
                assertTrue("mode=$mode, first=$first, last=$last", first.width > 0f)
                selected = 9
                frames()
                selected = 1
                frames()
                val middle = findLabel("Tab 1").boundsInRoot
                assertTrue("mode=$mode, middle=$middle, last=$last", middle.width > 0f)
            }
            click(activity.getString(R.string.action_clear_search))
            frames()
            assertEquals(listOf(""), inputs())
            assertNull(submitted)
            type("Edited")
            click(activity.getString(R.string.action_search))
            assertEquals("Edited", submitted)
        }
    }
}
