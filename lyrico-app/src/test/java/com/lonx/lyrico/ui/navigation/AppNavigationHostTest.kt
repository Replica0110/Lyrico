package com.lonx.lyrico.ui.navigation

import android.app.Application
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.ViewGroup
import androidx.activity.BackEventCompat
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.withDialogs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.KoinIsolatedContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
class AppNavigationHostTest {
    private class PageState : ViewModel() {
        var cleared = false
        override fun onCleared() {
            cleared = true
        }
    }

    private class SavedEditor(val handle: SavedStateHandle) : ViewModel()

    @Test
    fun savedStackRestoresTheSearchAndTheOpeningEditorsState() {
        val app = koinApplication { modules(module { viewModel { SavedEditor(get()) } }) }
        val editor = EditMetadataDestination("content://music/a%2Fb#1")
        val search = SearchCoverDestination("artist / album")
        var registry by mutableStateOf<SaveableStateRegistry?>(SaveableStateRegistry(null) { true })
        lateinit var navigator: AppNavigator
        lateinit var state: SavedEditor
        try {
            withDialogs(UiEngine.SALT, content = {
                val active = registry ?: return@withDialogs
                KoinIsolatedContext(app) {
                    CompositionLocalProvider(LocalSaveableStateRegistry provides active) {
                        AppNavigationHost(editor) { destination, nav ->
                            navigator = nav
                            if (destination == editor) state = koinViewModel<SavedEditor>()
                            BasicText(destination.toString())
                        }
                    }
                }
            }) {
                val original = state
                original.handle["draft"] = "edited"
                navigator.navigate(search)
                frames()
                val saved = requireNotNull(registry).performSave()
                registry = null
                frames()
                registry = SaveableStateRegistry(saved) { true }
                frames()
                assertTrue(search.toString() in texts())
                pressBack()
                frames()
                assertTrue(editor.toString() in texts())
                assertNotSame(original, state)
                assertEquals("edited", state.handle.get<String>("draft"))
            }
        } finally {
            app.close()
        }
    }

    @Test
    fun pushAndPopMoveTheCoveredPageOneQuarterAsFarInBothLayoutDirections() {
        for (direction in LayoutDirection.entries) {
            val sign = if (direction == LayoutDirection.Ltr) 1f else -1f
            lateinit var home: AppNavigator
            var homeX = 0f
            var detailX = 0f
            var width = 0f
            withDialogs(UiEngine.SALT, content = {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    AppNavigationHost(SettingsDestination) { destination, navigator ->
                        val root = destination == SettingsDestination
                        if (root) home = navigator
                        Box(Modifier.fillMaxSize().onGloballyPositioned {
                            width = it.size.width.toFloat()
                            val x = sign * it.positionInRoot().x
                            if (root) homeX = x else detailX = x
                        })
                    }
                }
            }) {
                fun assertMoving() {
                    assertTrue("detail x = $detailX", detailX > 0f && detailX < width)
                    assertTrue("home x = $homeX", homeX < 0f && homeX > -width / 4)
                    assertEquals(width - detailX, -4 * homeX, 3f)
                }
                home.navigate(SettingsAppearanceDestination())
                frames(7)
                assertMoving()
                frames()
                assertEquals(0f, detailX, 0f)

                val back = activity.onBackPressedDispatcher
                val edge = if (direction == LayoutDirection.Ltr) BackEventCompat.EDGE_LEFT else BackEventCompat.EDGE_RIGHT
                back.dispatchOnBackStarted(BackEventCompat(0f, 400f, 0f, edge))
                back.dispatchOnBackProgressed(BackEventCompat(width / 2, 400f, 0.5f, edge))
                frames(7)
                assertMoving()
                assertEquals(width / 2, detailX, 1f)
                back.dispatchOnBackCancelled()
                frames()
                assertEquals(0f, detailX, 0f)

                pressBack()
                frames(7)
                assertMoving()
                frames()
                assertEquals(0f, homeX, 0f)
            }
        }
    }

    @Test
    fun settingsAcceptsTouchWhileThePreviousPageIsStillVisible() {
        for (engine in UiEngine.entries) {
            lateinit var home: AppNavigator
            var homeVisible = false
            var taps = 0
            withDialogs(engine, content = {
                AppNavigationHost(SettingsDestination) { destination, navigator ->
                    if (destination == SettingsDestination) {
                        home = navigator
                        DisposableEffect(Unit) {
                            homeVisible = true
                            onDispose { homeVisible = false }
                        }
                        Box(Modifier.fillMaxSize())
                    } else {
                        Box(Modifier.fillMaxSize().clickable { taps++ }) { BasicText("appearance") }
                    }
                }
            }) {
                home.navigate(SettingsAppearanceDestination())
                frames(7)
                assertTrue(homeVisible)
                assertTrue("appearance" in texts())
                val view = activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0)
                val down = SystemClock.uptimeMillis()
                for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
                    val event = MotionEvent.obtain(down, down, action, 250f, 360f, 0)
                    event.source = InputDevice.SOURCE_TOUCHSCREEN
                    view.dispatchTouchEvent(event)
                    event.recycle()
                }
                frames()
                assertEquals(1, taps)
                assertFalse(homeVisible)
            }
        }
    }

    @Test
    fun coveredEditorDoesNotHandleSearchBackAndNewRequestDisposesOldEditor() {
        for (engine in UiEngine.entries) {
            var start by mutableStateOf(EditMetadataDestination("content://song", 1L))
            lateinit var editor: AppNavigator
            lateinit var state: PageState
            var exits = 0
            withDialogs(engine, content = {
                AppNavigationHost(start) { destination, navigator ->
                    if (destination is EditMetadataDestination) {
                        editor = navigator
                        state = viewModel { PageState() }
                        BackHandler { exits++ }
                        BasicText("editor")
                    } else {
                        BasicText("search")
                    }
                }
            }) {
                val first = state
                editor.navigate(SearchResultsDestination("title"))
                frames()
                assertTrue("search" in texts())
                pressBack()
                frames()
                assertFalse("search" in texts())
                assertEquals(0, exits)
                assertSame(first, state)
                pressBack()
                assertEquals(1, exits)
                start = start.copy(externalEditRequestId = 2L)
                frames()
                assertTrue(first.cleared)
                assertNotSame(first, state)
            }
        }
    }

    @Test
    fun switchingToADifferentArtistClearsOnlyTheReplacedDetail() {
        val pages = mutableMapOf<AppDestination, Pair<AppNavigator, PageState>>()
        val first = ArtistDetailDestination(1)
        val second = ArtistDetailDestination(2)
        val album = AlbumDetailDestination(3)
        withDialogs(UiEngine.MIUIX, content = {
            AppNavigationHost(LocalSearchDestination) { destination, navigator ->
                val state = viewModel { PageState() }
                pages[destination] = navigator to state
                BasicText(destination.toString())
            }
        }) {
            val search = pages.getValue(LocalSearchDestination)
            search.first.navigate(first)
            frames()
            val original = pages.getValue(first)
            original.first.navigate(album)
            frames()
            pages.getValue(album).first.navigate(first)
            frames()
            assertSame(original.second, pages.getValue(first).second)
            original.first.navigate(album)
            frames()
            pages.getValue(album).first.navigate(second)
            frames()
            assertTrue(original.second.cleared)
            assertFalse(search.second.cleared)
            assertNotSame(original.second, pages.getValue(second).second)
            pressBack()
            frames()
            assertSame(search.second, pages.getValue(LocalSearchDestination).second)
            assertTrue(pages.getValue(second).second.cleared)
        }
    }

    @Test
    fun roleSwitchKeepsHomeCompositionScrollAndRemember() {
        lateinit var home: AppNavigator
        var disposeCount = 0
        var token: Any? = null
        var listState: androidx.compose.foundation.lazy.LazyListState? = null
        withDialogs(UiEngine.MIUIX, content = {
            AppNavigationHost(SettingsDestination) { destination, navigator ->
                if (destination == SettingsDestination) {
                    home = navigator
                    token = remember { Any() }
                    val state = rememberLazyListState()
                    listState = state
                    LaunchedEffect(Unit) { state.scrollToItem(20) }
                    DisposableEffect(Unit) { onDispose { disposeCount++ } }
                    LazyColumn(state = state, modifier = Modifier.fillMaxSize()) {
                        items(50) { BasicText("row" + it) }
                    }
                } else {
                    BasicText("appearance")
                }
            }
        }) {
            frames()
            val originalToken = token
            val originalState = listState
            assertEquals(20, originalState!!.firstVisibleItemIndex)
            home.navigate(SettingsAppearanceDestination())
            frames()
            assertEquals(0, disposeCount)
            assertSame(originalToken, token)
            assertSame(originalState, listState)
            pressBack()
            frames()
            assertEquals(0, disposeCount)
            assertSame(originalToken, token)
            assertSame(originalState, listState)
            assertEquals(20, listState!!.firstVisibleItemIndex)
        }
    }
}
