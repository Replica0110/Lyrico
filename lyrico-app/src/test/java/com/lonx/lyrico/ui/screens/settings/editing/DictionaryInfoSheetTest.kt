package com.lonx.lyrico.ui.screens.settings.editing

import android.app.Application
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.material3.ripple
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.core.view.descendants
import com.lonx.lyrico.R
import com.lonx.lyrico.data.lyrics.InstalledDictionary
import com.lonx.lyrico.data.settings.ThemeMode
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.phonetics.PhoneticLanguage
import com.lonx.lyrico.ui.components.effect.MiuixBackdropContent
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.lonx.lyrico.ui.theme.LyricoMiuixTheme
import com.lonx.lyrico.ui.theme.LyricoSaltTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils.Companion.MiuixPopupHost
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DictionaryInfoSheetTest {
    @Test
    @Config(sdk = [28, 35])
    fun miuixDictionaryActions() = checkActions(UiEngine.MIUIX)

    @Test
    fun saltDictionaryActions() = checkActions(UiEngine.SALT)

    private fun checkActions(engine: UiEngine) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        val root = ComposeView(activity)
        val clock = BroadcastFrameClock()
        val scope = CoroutineScope(Dispatchers.Main.immediate + clock)
        val recomposer = Recomposer(scope.coroutineContext)
        val info = InstalledDictionary(PhoneticLanguage.JAPANESE, "Sample 1.2", "License body\n".repeat(100), 2048, "LPD2", 123)
        var dictionary by mutableStateOf<InstalledDictionary?>(null)
        val deleted = mutableListOf<PhoneticLanguage>()
        var nanos = 0L
        fun settle() {
            repeat(36) {
                Snapshot.sendApplyNotifications()
                shadowOf(Looper.getMainLooper()).idleFor(16, TimeUnit.MILLISECONDS)
                clock.sendFrame(nanos)
                nanos += 32_000_000L
                shadowOf(Looper.getMainLooper()).idle()
                root.measure(
                    View.MeasureSpec.makeMeasureSpec(360, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY),
                )
                root.layout(0, 0, 360, 800)
                (root.getChildAt(0) as ViewRootForTest).measureAndLayoutForTest()
            }
        }
        fun nodes() = (listOf(root) + ShadowDialog.getShownDialogs().filter { it.isShowing }
            .mapNotNull { it.window?.decorView as? ViewGroup })
            .flatMap { it.descendants.filterIsInstance<ViewRootForTest>().toList() }
            .flatMap { it.semanticsOwner.getAllSemanticsNodes(mergingEnabled = true) }
        fun texts() = nodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text }
        fun click(resource: Int) {
            val text = activity.getString(resource)
            val node = nodes().lastOrNull {
                it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { value -> value.text == text }
            } ?: error("Missing $text in " + texts())
            assertTrue(node.config[SemanticsActions.OnClick].action!!.invoke())
            settle()
        }
        try {
            scope.launch { recomposer.runRecomposeAndApplyChanges() }
            root.setParentCompositionContext(recomposer)
            root.setContent {
                CompositionLocalProvider(LocalUiEngine provides engine) {
                    val body: @Composable () -> Unit = {
                        DictionaryInfoSheet(dictionary, { dictionary = null }, deleted::add)
                    }
                    when (engine) {
                        UiEngine.SALT -> LyricoSaltTheme(ThemeMode.DARK, Color.Blue, false, ripple(), body)
                        UiEngine.MIUIX -> LyricoMiuixTheme(ThemeMode.LIGHT, null, false) {
                            Scaffold(popupHost = { MiuixPopupHost() }) { MiuixBackdropContent { body() } }
                        }
                    }
                }
            }
            activity.setContentView(root)
            settle()
            dictionary = info
            settle()
            assertTrue(texts().toString(), texts().containsAll(listOf(info.version, info.format, "123")))
            assertFalse(info.license in texts())
            click(R.string.annotation_remove)
            click(R.string.cancel)
            assertTrue(deleted.isEmpty())
            assertTrue(info.version in texts())
            click(R.string.annotation_license)
            assertTrue("Missing license text", info.license in texts())
            val window = ShadowDialog.getShownDialogs().lastOrNull { it.isShowing }
            if (window != null) {
                window.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK))
                window.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK))
            } else {
                activity.onBackPressedDispatcher.onBackPressed()
            }
            settle()
            assertFalse("Back must close the license", info.license in texts())
            assertTrue("Back must return to dictionary info", info.version in texts())
            click(R.string.annotation_remove)
            click(R.string.common_delete)
            assertEquals(listOf(info.language), deleted)
            assertEquals(null, dictionary)
        } finally {
            root.disposeComposition()
            recomposer.cancel()
            scope.cancel()
            controller.pause().stop().destroy()
        }
    }
}
