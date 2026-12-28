package com.lonx.lyrico.ui.components.bar

import android.app.Application
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.MiuixTopBarEffect
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.search.SearchSourceTabStyle
import com.lonx.lyrico.ui.components.dialog.DialogTestHost
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.effect.FloatingSearchSurfaceMiuix
import com.lonx.lyrico.ui.components.effect.LocalFloatingSearchSurfaceMiuix
import com.lonx.lyrico.ui.components.effect.rememberFloatingSearchSurfaceMiuix
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.tabs.SourcePillTab
import com.lonx.lyrico.ui.components.tabs.SourcePillTabRow
import com.lonx.lyrico.ui.screens.search.LocalSearchPillTabRow
import com.lonx.lyrico.ui.screens.search.LocalSearchTab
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
    fun searchShadowFadesInAndOutAndCanReverseDuringOverscroll() {
        var scrolled by mutableStateOf(false)
        lateinit var behavior: PageScrollBehavior
        lateinit var surface: FloatingSearchSurfaceMiuix
        val query = TextFieldState("Search")
        withDialogs(UiEngine.MIUIX, content = {
            val scroll = rememberPageScrollBehavior { scrolled }
            OnlineSearchMiuix(
                title = "Search",
                scrollBehavior = scroll,
                onBack = {},
                searchField = { SearchBar(query, modifier = it) },
                sourceTabs = {
                    val current = checkNotNull(LocalFloatingSearchSurfaceMiuix.current)
                    SideEffect {
                        behavior = scroll
                        surface = current
                    }
                    SourcePillTabRow(
                        List(3) { SourcePillTab("Tab $it", imageVector = LucideIcons.Search) },
                        0, SearchSourceTabStyle.ICON_ONLY, {},
                    )
                },
            ) {}
        }) {
            val initial = visibleTab("Tab 1")
            assertEquals(0f, surface.shadowAlpha, 0f)
            scrolled = true
            frames(6)
            assertTrue(surface.shadowAlpha > 0f && surface.shadowAlpha < 1f)
            frames()
            assertEquals(1f, surface.shadowAlpha, 0f)
            scrolled = false
            frames(6)
            val fading = surface.shadowAlpha
            assertTrue(fading > 0f && fading < 1f)
            behavior.state.overscrollOffset = -24f
            frames(7)
            assertTrue(surface.shadowAlpha > fading && surface.shadowAlpha < 1f)
            behavior.state.overscrollOffset = 0f
            frames()
            assertEquals(0f, surface.shadowAlpha, 0f)
            assertEquals(initial, visibleTab("Tab 1"))
            assertEquals(listOf("Search"), inputs())
        }
    }

    @Test
    fun localSearchUsesCompactTabsAfterLyricsSettingLoads() {
        var ready by mutableStateOf(false)
        var selected by mutableStateOf(0)
        var scrolled by mutableStateOf(false)
        lateinit var surface: FloatingSearchSurfaceMiuix
        val tabs = LocalSearchTab.entries
        withDialogs(UiEngine.MIUIX, content = {
            val backdrop = rememberMiuixTopBarBackdrop(enabled = true)
            val current = rememberFloatingSearchSurfaceMiuix(backdrop?.miuix, rememberPageScrollBehavior { scrolled })
            SideEffect { surface = current }
            CompositionLocalProvider(LocalFloatingSearchSurfaceMiuix provides current) {
                LocalSearchPillTabRow(
                    tabs = if (ready) tabs else tabs - LocalSearchTab.Lyrics,
                    selectedTabIndex = selected,
                    onTabSelected = { selected = it },
                    ready = ready,
                )
            }
        }) {
            ready = true
            frames()
            val first = visibleTab(activity.getString(tabs.first().labelRes))
            val second = activity.getString(tabs[1].labelRes)
            assertEquals(8f, visibleTab(second).left - first.right, 1f)
            scrolled = true
            frames(6)
            assertTrue(surface.shadowAlpha > 0f && surface.shadowAlpha < 1f)
            assertEquals(first, visibleTab(activity.getString(tabs.first().labelRes)))
            click(second)
            assertEquals(1, selected)
            scrolled = false
            selected = tabs.lastIndex
            frames()
            assertEquals(0f, surface.shadowAlpha, 0f)
            visibleTab(activity.getString(tabs.last().labelRes))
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
            assertEquals(8f, visibleTab("Tab 1").left - visibleTab("Tab 0").right, 1f)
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
                visibleTab("Tab 9")
                selected = 0
                frames()
                val first = visibleTab("Tab 0")
                if (mode == SearchSourceTabStyle.ICON_ONLY) {
                    assertEquals(first.height, first.width, 1f)
                }
                assertEquals(8f, visibleTab("Tab 1").left - first.right, 1f)
                selected = 9
                frames()
                selected = 1
                frames()
                visibleTab("Tab 1")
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

    private fun DialogTestHost.visibleTab(label: String) = generateSequence(findLabel(label)) { it.parent }
        .first { SemanticsActions.OnClick in it.config }
        .let { button ->
            val bounds = button.boundsInRoot
            val message = "label=$label, bounds=$bounds"
            assertTrue(message, bounds.width > 0f)
            assertEquals(message, 35f, bounds.height, 1f)
            assertEquals(message, button.size.width.toFloat(), bounds.width, 1f)
            bounds
        }
}
