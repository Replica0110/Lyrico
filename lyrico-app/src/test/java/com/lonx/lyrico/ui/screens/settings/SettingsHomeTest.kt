package com.lonx.lyrico.ui.screens.settings

import android.app.Application
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ripple
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.ThemeMode
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.lonx.lyrico.ui.theme.LyricoMiuixTheme
import com.lonx.lyrico.ui.theme.LyricoSaltTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowChoreographer
import java.time.Duration
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsHomeTest {
    @Test fun miuixSearch() = checkSearch(UiEngine.MIUIX)
    @Test fun saltSearch() = checkSearch(UiEngine.SALT)

    private fun checkSearch(engine: UiEngine) {
        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        val clock = BroadcastFrameClock()
        val scope = CoroutineScope(Dispatchers.Main.immediate + clock)
        val recomposer = Recomposer(scope.coroutineContext)
        var nanos = 0L
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        val root = ComposeView(activity)
        val opened = mutableStateOf<Setting?>(null)
        var focused = false
        fun settle() {
            repeat(4) {
                Snapshot.sendApplyNotifications()
                shadowOf(Looper.getMainLooper()).idleFor(16, TimeUnit.MILLISECONDS)
                clock.sendFrame(nanos)
                nanos += 16_000_000L
                shadowOf(Looper.getMainLooper()).idle()
                root.measure(
                    View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(1600, View.MeasureSpec.EXACTLY),
                )
                root.layout(0, 0, 720, 1600)
                (root.getChildAt(0) as ViewRootForTest).measureAndLayoutForTest()
            }
        }
        fun nodes() = (root.getChildAt(0) as ViewRootForTest).semanticsOwner.getAllSemanticsNodes(mergingEnabled = false)
        fun label(res: Int) = nodes().singleOrNull { node ->
            node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == activity.getString(res) } == true
        } ?: error("Missing ${activity.getString(res)} in ${nodes().mapNotNull { it.config.getOrNull(SemanticsProperties.Text) }}")
        fun searchField() = nodes().single { SemanticsActions.SetText in it.config }
        fun type(text: String) {
            val action = searchField().config[SemanticsActions.SetText]
            assertTrue(action.action!!.invoke(AnnotatedString(text)))
            settle()
        }

        try {
            scope.launch { recomposer.runRecomposeAndApplyChanges() }
            root.setParentCompositionContext(recomposer)
            root.setContent {
                val pages = rememberSaveableStateHolder()
                val content: @Composable () -> Unit = {
                    if (opened.value == null) {
                        pages.SaveableStateProvider("home") {
                            SettingsHome(rememberTextFieldState(), proActivated = false, onBack = { error("Unexpected exit") }) {
                                setting, _ -> opened.value = setting
                            }
                        }
                    } else {
                        val target = remember { SettingFocus(Setting.ProxyType) }
                        SettingsPage(engine, true, {}, focus = target, onFocused = { focused = true }) {
                            section(SettingsSection.Updates) {
                                repeat(15) { Action(Setting.CheckUpdate, onClick = {}) }
                            }
                            section(SettingsSection.Connection) {
                                repeat(16) { Action(Setting.Proxy, onClick = {}) }
                                Action(Setting.ProxyType, onClick = {})
                                repeat(4) { Action(Setting.ProxyAddress, onClick = {}) }
                            }
                        }
                    }
                }
                CompositionLocalProvider(LocalUiEngine provides engine) {
                    when (engine) {
                        UiEngine.MIUIX -> LyricoMiuixTheme(ThemeMode.LIGHT, null, false, content)
                        UiEngine.SALT -> LyricoSaltTheme(ThemeMode.LIGHT, Color.Blue, false, ripple(), content)
                    }
                }
            }
            activity.setContentView(root)
            settle()
            assertTrue(label(R.string.search_settings).boundsInRoot.bottom <=
                label(R.string.settings_section_interface_language).boundsInRoot.top)
            val fieldId = searchField().id
            type("no-such-setting")
            label(R.string.search_empty)
            // Four frames per edit keeps these changes within the fade duration.
            type("proxy")
            label(R.string.network_proxy)
            label(R.string.network_proxy_address)
            val resultId = label(R.string.network_proxy_type).id
            type("socks5")
            val result = label(R.string.network_proxy_type)
            assertEquals(fieldId, searchField().id)
            assertEquals(resultId, result.id)
            val clickable = generateSequence(result) { it.parent }.first { SemanticsActions.OnClick in it.config }
            assertTrue(clickable.config[SemanticsActions.OnClick].action!!.invoke())
            settle()
            assertEquals(Setting.ProxyType, opened.value)
            assertTrue(focused)
            val bounds = label(R.string.network_proxy_type).boundsInRoot
            assertTrue("$bounds", bounds.height > 0 && bounds.top > 0 && bounds.bottom < root.height)
            opened.value = null
            settle()
            label(R.string.network_proxy_type)
            assertEquals("socks5", searchField().config[SemanticsProperties.EditableText].text)
            activity.onBackPressedDispatcher.onBackPressed()
            settle()
            label(R.string.settings_section_interface_language)

            type("e")
            val results = SettingsSearch(activity.resources, engine).find("e")
            // The search bar is item zero, followed by one lazy item per subtitle group.
            val cards = results.groupBy { it.path.substringBefore(" › ") }.values.toList()
            val index = cards.indices.last { i ->
                val first = cards[i].first()
                first.target == null && results.count { it.title == first.title } == 1
            }
            val deep = cards[index].first()
            assertTrue(nodes().none { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == deep.title } == true
            })
            val list = nodes().single { SemanticsActions.ScrollToIndex in it.config }
            assertTrue(list.config[SemanticsActions.ScrollToIndex].action!!.invoke(index + 1))
            settle()
            val row = label(deep.setting.title)
            val scrolledTop = row.boundsInRoot.top
            val action = generateSequence(row) { it.parent }.first { SemanticsActions.OnClick in it.config }
            assertTrue(action.config[SemanticsActions.OnClick].action!!.invoke())
            settle()
            assertEquals(deep.setting, opened.value)
            opened.value = null
            settle()
            assertEquals(scrolledTop, label(deep.setting.title).boundsInRoot.top, 1f)
        } finally {
            root.disposeComposition()
            recomposer.cancel()
            scope.cancel()
            controller.pause().stop().destroy()
            ShadowChoreographer.setPaused(false)
        }
    }
}
