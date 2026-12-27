package com.lonx.lyrico.ui.screens.settings.library

import android.app.Application
import android.view.ViewGroup
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.core.view.descendants
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.platform.player.ASK_FOR_PLAYER
import com.lonx.lyrico.ui.components.dialog.DialogTestHost
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.TopMessageState
import com.lonx.lyrico.ui.components.preference.SettingsItemsMiuix
import com.lonx.lyrico.ui.components.preference.SettingsItemsSalt
import com.lonx.lyrico.ui.screens.settings.SettingsItemsScope
import com.lonx.lyrico.ui.screens.settings.SettingsViewModel.DefaultPlayerState
import java.util.concurrent.TimeUnit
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
class DefaultPlayerSettingTest {
    @Test
    fun pickerWaitsForPreferencesAndSavesBothBuiltInAndAskEveryTime() {
        for (engine in UiEngine.entries) {
            val items = if (engine == UiEngine.SALT) SettingsItemsSalt else SettingsItemsMiuix
            val scope = SettingsItemsScope(items, focus = null, animateChanges = false)
            val messages = TopMessageState()
            var player by mutableStateOf<DefaultPlayerState?>(null)
            val selections = mutableListOf<String?>()
            withDialogs(engine, content = {
                CompositionLocalProvider(LocalTopMessages provides messages) {
                    scope.DefaultPlayerSetting(player) {
                        selections.add(it)
                        player = DefaultPlayerState(it, null)
                    }
                }
            }) {
                val title = activity.getString(R.string.default_player)
                val builtIn = activity.getString(R.string.player_builtin)
                val ask = activity.getString(R.string.default_player_none)
                assertFalse(enabled(title))
                assertFalse(builtIn in texts())
                player = DefaultPlayerState(ASK_FOR_PLAYER, null)
                frames()
                assertTrue(enabled(title))
                assertTrue(ask in texts())
                fun openPicker() {
                    click(title)
                    // 包管理器查询在 IO 线程，等结果进入组合后再完成面板动画。
                    val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
                    while (activity.getString(R.string.choose_player) !in texts() && System.nanoTime() < deadline) {
                        Thread.sleep(5)
                        frames(2)
                    }
                    frames()
                    assertTrue("$engine ${texts()}: ${messages.visible.map { it.message.text }}", builtIn in texts() && ask in texts())
                }
                openPicker()
                click(builtIn)
                frames()
                assertTrue(builtIn in texts())
                openPicker()
                click(ask)
                frames()
                assertEquals(listOf(null, ASK_FOR_PLAYER), selections)
                assertTrue(ask in texts())
            }
        }
    }

    private fun DialogTestHost.enabled(title: String): Boolean {
        val nodes = activity.requireViewById<ViewGroup>(android.R.id.content)
            .descendants.filterIsInstance<ViewRootForTest>().single()
            .semanticsOwner.getAllSemanticsNodes(mergingEnabled = false)
        val text = nodes.single { node ->
            node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == title }
        }
        val row = generateSequence(text) { it.parent }.firstOrNull { SemanticsActions.OnClick in it.config }
        return row != null && SemanticsProperties.Disabled !in row.config
    }
}
