package com.lonx.lyrico.ui.components.library

import android.app.Application
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.ViewGroup
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollDispatcher
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.MiuixTopBarEffect
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.bar.SelectionTopBarState
import com.lonx.lyrico.ui.components.dialog.DialogTestHost
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.effect.LocalUiAppearance
import com.lonx.lyrico.ui.components.text.AppText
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
class LibraryDetailScaffoldTest {
    @Test
    fun miuixRelatedPageExitsSelection() = checkTabs(UiEngine.MIUIX)

    @Test
    fun glassTabsStayAvailableAfterHeaderCollapse() = checkTabs(UiEngine.MIUIX, MiuixTopBarEffect.GLASS_BLUR)

    @Test
    fun saltRelatedPageExitsSelection() = checkTabs(UiEngine.SALT)

    @Test
    fun songSwipesSelectInBothDirectionsAndOnlyTabsChangePages() {
        UiEngine.entries.forEach { engine ->
            var swipes by mutableStateOf(0)
            var songY = 0f
            var songTop = 0f
            var headerBottom = 0f
            withDialogs(engine, content = {
                LibraryDetailScaffold(
                    name = "Artist A",
                    relatedTab = "Related",
                    selection = if (swipes == 0) null else SelectionTopBarState("Selected", false, { swipes = 0 }, {}),
                    onBack = {},
                    actions = {},
                    header = {
                        AppText("Header", Modifier.height(100.dp).onGloballyPositioned {
                            headerBottom = it.boundsInRoot().bottom
                        })
                    },
                    songs = {
                        item {
                            SelectableLibraryItem(
                                itemKey = "track",
                                modifier = Modifier.onGloballyPositioned {
                                    songY = it.boundsInRoot().center.y
                                    songTop = it.boundsInRoot().top
                                },
                                isSelectionMode = swipes > 0,
                                onClick = {},
                                onSwipeSelection = { swipes++ },
                            ) {
                                AppText("Song A", Modifier.height(64.dp))
                            }
                        }
                    },
                    related = { LibraryDetailGrid { item { AppText("Album A", Modifier.height(80.dp)) } } },
                )
            }) {
                val y = songY
                swipe(310f, 50f, y)
                assertEquals(1, swipes)
                assertTrue("Song A" in texts())
                swipe(50f, 310f, y)
                assertEquals(2, swipes)
                assertTrue("Song A" in texts())

                val tabY = (headerBottom + songTop) / 2f
                swipe(80f, 270f, tabY)
                if (engine == UiEngine.SALT) {
                    // Salt 延用原有点击式标签，不响应 Miuix 的拖动切页手势。
                    assertEquals(2, swipes)
                    click("Related")
                    frames()
                }
                assertEquals(0, swipes)
                assertTrue("Album A" in texts())
                swipe(50f, 310f, y)
                assertTrue("Album A" in texts())
                if (engine == UiEngine.MIUIX) {
                    swipe(270f, 80f, tabY)
                } else {
                    click(activity.getString(R.string.artist_tab_songs))
                    frames()
                }
                assertTrue("Song A" in texts())
                swipe(50f, 310f, y)
                assertEquals(1, swipes)
            }
        }
    }

    private fun DialogTestHost.swipe(start: Float, end: Float, y: Float) {
        val view = activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0)
        val down = SystemClock.uptimeMillis()
        fun touch(action: Int, x: Float) {
            val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x, y, 0)
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            view.dispatchTouchEvent(event)
            event.recycle()
            frames(1)
        }
        touch(MotionEvent.ACTION_DOWN, start)
        repeat(10) { touch(MotionEvent.ACTION_MOVE, start + (end - start) * (it + 1) / 10f) }
        touch(MotionEvent.ACTION_UP, end)
        frames()
    }

    private fun checkTabs(engine: UiEngine, effect: MiuixTopBarEffect = MiuixTopBarEffect.STANDARD) {
        var selecting by mutableStateOf(false)
        var relatedComposed = false
        val scroll = NestedScrollDispatcher()
        val connection = object : NestedScrollConnection {}
        withDialogs(engine, content = {
            CompositionLocalProvider(LocalUiAppearance provides UiAppearanceSettings(miuixTopBar = effect)) {
                LibraryDetailScaffold(
                    name = "Artist A",
                    relatedTab = "Related",
                    selection = if (selecting) {
                        SelectionTopBarState("One selected", false, { selecting = false }, {})
                    } else null,
                    onBack = {},
                    actions = {},
                    header = { AppText("Header") },
                    songs = { item { AppText("Song A", Modifier.nestedScroll(connection, scroll)) } },
                    related = {
                        SideEffect { relatedComposed = true }
                        LibraryDetailGrid(columns = 2) {
                            item { AppText("Album A") }
                            item { AppText("Album B") }
                        }
                    },
                )
            }
        }) {
            assertTrue("Song A" in texts())
            assertEquals(engine == UiEngine.SALT, "Artist A" in texts())
            scroll.dispatchPreScroll(Offset(0f, -250f), NestedScrollSource.UserInput)
            frames()
            assertTrue("Artist A" in texts())
            assertFalse(relatedComposed)
            click("Related")
            frames()
            assertTrue(relatedComposed)
            assertTrue(texts().containsAll(listOf("Artist A", "Album A")))
            click(activity.getString(R.string.artist_tab_songs))
            frames()
            scroll.dispatchPostScroll(Offset.Zero, Offset(0f, 250f), NestedScrollSource.UserInput)
            frames()
            assertEquals(engine == UiEngine.SALT, "Artist A" in texts())
            selecting = true
            frames()
            click("Related")
            frames()
            assertFalse(selecting)
            assertTrue(texts().containsAll(listOf("Header", "Album A", "Album B")))
            click(activity.getString(R.string.artist_tab_songs))
            frames()
            assertTrue("Song A" in texts())
        }
    }
}
