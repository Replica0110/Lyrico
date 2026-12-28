package com.lonx.lyrico.ui.screens.library

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.ThemeMode
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.DialogTestHost
import com.lonx.lyrico.ui.components.effect.LocalUiAppearance
import com.lonx.lyrico.ui.components.effect.forPlatform
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.lonx.lyrico.ui.theme.LyricoMiuixTheme
import com.lonx.lyrico.ui.withComposeHost
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import top.yukonga.miuix.kmp.basic.Text

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "zh-rCN-w900dp-h400dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GlassLibraryNavigationTest {
    @Test
    fun railKeepsControlsClearAndChangesTabsWhenExpandedCollapsedAndPlain() {
        withComposeHost(width = 900, height = 400, frameMillis = 32) {
            var selected by mutableStateOf(LibraryTab.Songs)
            var glass by mutableStateOf(true)
            var bottom = 1.dp
            setContent {
                CompositionLocalProvider(
                    LocalUiEngine provides UiEngine.MIUIX,
                    LocalUiAppearance provides UiAppearanceSettings(miuixGlass = glass).forPlatform(35),
                ) {
                    LyricoMiuixTheme(ThemeMode.LIGHT, null, false) {
                        LibraryHomeMiuix(
                            tabs = LibraryTab.entries,
                            selectedTab = selected,
                            useNavigationRail = true,
                            floatingBottomBarEnabled = true,
                            onTabSelected = { selected = it },
                            onBottomPaddingChange = { bottom = it },
                        ) { modifier ->
                            Box(modifier) { Text("Toolbar") }
                        }
                    }
                }
            }
            with(DialogTestHost(UiEngine.MIUIX, this)) {
                frames()
                val artists = activity.getString(LibraryTab.Artists.titleRes)
                val albums = activity.getString(LibraryTab.Albums.titleRes)
                val expandedStart = findLabel("Toolbar").boundsInRoot.left
                assertTrue(expandedStart > findLabel(artists).boundsInRoot.right)
                assertEquals(0.dp, bottom)
                click(artists)
                frames()
                assertEquals(LibraryTab.Artists, selected)

                click(activity.getString(R.string.collapse_navigation_rail))
                frames()
                val collapsed = findLabel("Toolbar").boundsInRoot
                assertTrue(collapsed.top > findLabel(albums).boundsInRoot.bottom)
                assertTrue(collapsed.left < expandedStart)
                click(albums)
                frames()
                assertEquals(LibraryTab.Albums, selected)

                click(activity.getString(R.string.expand_navigation_rail))
                frames()
                assertEquals(expandedStart, findLabel("Toolbar").boundsInRoot.left, 1f)
                click(artists)
                frames()
                assertEquals(LibraryTab.Artists, selected)

                glass = false
                frames()
                val plain = findLabel("Toolbar").boundsInRoot
                assertTrue(plain.left > 0f && plain.left < expandedStart)
                assertTrue(plain.top < collapsed.top)
                click(albums)
                frames()
                assertEquals(LibraryTab.Albums, selected)
            }
        }
    }
}
