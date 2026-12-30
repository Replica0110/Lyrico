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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
    fun predictiveBackDuringEntryDoesNotMisalignAndReturnsAfterEntry() {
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
                        }) { BasicText(if (root) "home" else "detail") }
                    }
                }
            }) {
                fun assertMoving() {
                    assertTrue("detail x = $detailX", detailX > 0f && detailX < width)
                    assertTrue("home x = $homeX", homeX < 0f && homeX > -width / 4)
                    assertEquals(width - detailX, -4 * homeX, 3f)
                }
                val back = activity.onBackPressedDispatcher
                val edge = if (direction == LayoutDirection.Ltr) {
                    BackEventCompat.EDGE_LEFT
                } else {
                    BackEventCompat.EDGE_RIGHT
                }
                // 入场中侧滑提交：不 seek，入场播完后返回上一页。
                home.navigate(SettingsAppearanceDestination())
                frames(7)
                assertMoving()
                back.dispatchOnBackStarted(BackEventCompat(0f, 400f, 0f, edge))
                back.dispatchOnBackProgressed(BackEventCompat(width / 2, 400f, 0.5f, edge))
                frames(3)
                assertMoving()
                back.onBackPressed()
                frames()
                frames()
                assertEquals(0f, homeX, 0f)
                assertTrue("home" in texts())
                assertFalse("detail" in texts())
                // 首页多按一次返回，不影响下次打开的页面。
                pressBack()
                frames()
                home.navigate(SettingsAppearanceDestination())
                frames()
                assertEquals(0f, detailX, 0f)
                assertTrue("detail" in texts())
                // 入场中侧滑取消：停在新页，之后正常返回。
                pressBack()
                frames()
                home.navigate(SettingsAppearanceDestination())
                frames(7)
                assertMoving()
                back.dispatchOnBackStarted(BackEventCompat(0f, 400f, 0f, edge))
                back.dispatchOnBackProgressed(BackEventCompat(width / 2, 400f, 0.5f, edge))
                frames(3)
                assertMoving()
                back.dispatchOnBackCancelled()
                frames()
                assertEquals(0f, detailX, 0f)
                assertTrue("detail" in texts())
                pressBack()
                frames()
                assertEquals(0f, homeX, 0f)
            }
        }
    }

    @Test
    fun confirmedBackDuringEntryRejectsFurtherNavigation() {
        val pages = mutableMapOf<AppDestination, AppNavigator>()
        withDialogs(UiEngine.SALT, content = {
            AppNavigationHost(SettingsDestination) { destination, navigator ->
                pages[destination] = navigator
                BasicText(destination.toString())
            }
        }) {
            val home = pages.getValue(SettingsDestination)
            home.navigate(SettingsAppearanceDestination())
            frames(7)
            pressBack()
            // 业务退场已确认：退场页与下层页的后续导航都拒绝。
            pages.getValue(SettingsAppearanceDestination())
                .navigate(ArtistDetailDestination(1))
            home.navigate(ArtistDetailDestination(2))
            frames()
            assertTrue(SettingsDestination.toString() in texts())
            assertFalse(SettingsAppearanceDestination().toString() in texts())
            assertFalse(ArtistDetailDestination(1).toString() in texts())
            assertFalse(ArtistDetailDestination(2).toString() in texts())
            // 退场完成后不残留排队，下次打开正常。
            home.navigate(SettingsAppearanceDestination())
            frames()
            assertTrue(SettingsAppearanceDestination().toString() in texts())
        }
    }

    @Test
    fun coverResultDeliveredOnceAfterEntryAndRejectsStaleCallbacks() {
        val editor = EditMetadataDestination("content://song")
        val search = SearchCoverDestination("title")
        val pages = mutableMapOf<AppDestination, AppNavigator>()
        withDialogs(UiEngine.SALT, content = {
            AppNavigationHost(editor) { destination, navigator ->
                pages[destination] = navigator
                BasicText(destination.toString())
            }
        }) {
            pages.getValue(editor).navigate(search)
            frames(7)
            val searchNav = pages.getValue(search)
            searchNav.returnCover("cover")
            // 退场已确认：重复回传与后续导航都拒绝，结果等出栈后交付。
            searchNav.returnCover("twice")
            searchNav.navigate(ArtistDetailDestination(1))
            assertEquals(null, pages.getValue(editor).editorResult)
            frames()
            assertTrue(editor.toString() in texts())
            assertFalse(search.toString() in texts())
            val result = pages.getValue(editor).editorResult as EditorResult.Cover
            assertEquals("cover", result.url)
            pages.getValue(editor).consumeEditorResult()
            assertEquals(null, pages.getValue(editor).editorResult)
        }
    }

    @Test
    fun coverResultAndStackRestoreTogetherAfterRecreate() {
        val editor = EditMetadataDestination("content://song")
        val search = SearchCoverDestination("title")
        var registry by mutableStateOf<SaveableStateRegistry?>(SaveableStateRegistry(null) { true })
        val pages = mutableMapOf<AppDestination, AppNavigator>()
        withDialogs(UiEngine.SALT, content = {
            val active = registry ?: return@withDialogs
            CompositionLocalProvider(LocalSaveableStateRegistry provides active) {
                AppNavigationHost(editor) { destination, navigator ->
                    pages[destination] = navigator
                    BasicText(destination.toString())
                }
            }
        }) {
            pages.getValue(editor).navigate(search)
            frames(7)
            pages.getValue(search).returnCover("cover")
            val saved = requireNotNull(registry).performSave()
            registry = null
            frames()
            registry = SaveableStateRegistry(saved) { true }
            frames()
            // 恢复后直接回到编辑页并交付结果，不停留在搜索页。
            assertTrue(editor.toString() in texts())
            assertFalse(search.toString() in texts())
            val result = pages.getValue(editor).editorResult as EditorResult.Cover
            assertEquals("cover", result.url)
        }
    }

    @Test
    fun consecutiveEntryAtLastFrameKeepsGuardForNewPage() {
        // 设置入场结束的那一帧打开外观：上一页的结束回调不能清掉外观的入场状态，
        // 否则外观入场中侧滑会 seek 转场导致错位。
        run {
            val pages = mutableMapOf<AppDestination, AppNavigator>()
            val positions = mutableMapOf<AppDestination, Float>()
            var width = 0f
            var settingsMoved = false
            var openedAppearance = false
            withDialogs(UiEngine.SALT, content = {
                AppNavigationHost(LibraryHomeDestination) { destination, navigator ->
                    pages[destination] = navigator
                    Box(Modifier.fillMaxSize().onGloballyPositioned {
                        width = it.size.width.toFloat()
                        positions[destination] = it.positionInRoot().x
                        // 在设置入场结束的那一帧打开外观。
                        if (destination == SettingsDestination) {
                            if (it.positionInRoot().x > 0f) settingsMoved = true
                            if (settingsMoved && it.positionInRoot().x == 0f && !openedAppearance) {
                                openedAppearance = true
                                navigator.navigate(SettingsAppearanceDestination())
                            }
                        }
                    }) { BasicText(destination.toString()) }
                }
            }) {
                pages.getValue(LibraryHomeDestination).navigate(SettingsDestination)
                repeat(40) { if (!openedAppearance) frames(1) }
                assertTrue(openedAppearance)
                frames(7)
                // 外观入场中侧滑到一半：守卫仍在则不 seek 转场，
                // 外观页位置应停留在入场轨迹上，而不是被拖到半屏。
                val back = activity.onBackPressedDispatcher
                back.dispatchOnBackStarted(
                    BackEventCompat(0f, 400f, 0f, BackEventCompat.EDGE_LEFT),
                )
                back.dispatchOnBackProgressed(
                    BackEventCompat(width / 2, 400f, 0.5f, BackEventCompat.EDGE_LEFT),
                )
                frames(3)
                val guardedX = positions.getValue(SettingsAppearanceDestination())
                assertTrue(
                    "guarded x = $guardedX",
                    guardedX >= 0f && guardedX < width / 4,
                )
                back.onBackPressed()
                frames()
                frames()
                assertTrue(SettingsDestination.toString() in texts())
                assertFalse(SettingsAppearanceDestination().toString() in texts())
            }
        }
    }

    @Test
    fun recreateAfterConfirmedBackDoesNotRecreateSearchPage() {
        // 带关键词进入搜索、入场中按返回、出栈前重建宿主：
        // 恢复时须在 NavDisplay 创建搜索页之前完成出栈，同一关键词只搜一次。
        val editor = EditMetadataDestination("content://song")
        val search = SearchResultsDestination("title")
        var registry by mutableStateOf<SaveableStateRegistry?>(SaveableStateRegistry(null) { true })
        val pages = mutableMapOf<AppDestination, AppNavigator>()
        var searches = 0
        withDialogs(UiEngine.SALT, content = {
            val active = registry ?: return@withDialogs
            CompositionLocalProvider(LocalSaveableStateRegistry provides active) {
                AppNavigationHost(editor) { destination, navigator ->
                    pages[destination] = navigator
                    if (destination == search) LaunchedEffect(Unit) { searches++ }
                    BasicText(destination.toString())
                }
            }
        }) {
            pages.getValue(editor).navigate(search)
            frames(7)
            assertEquals(1, searches)
            pressBack()
            val saved = requireNotNull(registry).performSave()
            registry = null
            frames()
            registry = SaveableStateRegistry(saved) { true }
            frames()
            assertEquals(1, searches)
            assertTrue(editor.toString() in texts())
            assertFalse(search.toString() in texts())
        }
    }
}
