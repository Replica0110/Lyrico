package com.lonx.lyrico.ui.screens.settings.editing

import android.app.Application
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.ripple
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.core.view.descendants
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.ThemeMode
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.phonetics.PhoneticLanguage
import com.lonx.lyrico.ui.components.effect.MiuixBackdropContent
import com.lonx.lyrico.ui.components.lyrics.ReadingOverrides
import com.lonx.lyrico.ui.screens.settings.SettingsValueDialog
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
class AnnotationDialogTest {
    @Test
    @Config(sdk = [28, 35])
    fun miuixReadingDialog() = checkReadings(UiEngine.MIUIX)

    @Test
    @Config(sdk = [28, 35])
    fun miuixValueDialog() = checkValue(UiEngine.MIUIX)

    @Test
    fun saltReadingDialog() = checkReadings(UiEngine.SALT)

    @Test
    fun saltValueDialog() = checkValue(UiEngine.SALT)

    private fun checkReadings(engine: UiEngine) {
        var readings by mutableStateOf(emptyMap<String, String>())
        val changes = mutableListOf<Map<String, String>>()
        withDialogs(engine, content = {
            Column {
                ReadingOverrides(
                    language = PhoneticLanguage.JAPANESE,
                    readings = readings,
                    songOnly = true,
                    onChange = {
                        readings = it
                        changes.add(it)
                    },
                ) { add -> BasicText("New", Modifier.clickable(onClick = add)) }
            }
        }) {
            val add = activity.getString(R.string.annotation_add_reading)
            click("New")
            frames()
            type("空", "そら")
            close(R.string.cancel, add)
            assertTrue(changes.isEmpty())

            click("New")
            frames()
            assertEquals(listOf("", ""), inputs())
            type("海", "うみ")
            close(R.string.confirm, add)
            assertEquals(listOf(mapOf("海" to "うみ")), changes)

            click("New")
            frames()
            type("海", "うみ")
            assertTrue(activity.getString(R.string.duplicate_item) in texts())
            close(R.string.cancel, add)
            assertEquals(1, changes.size)

            val pair = activity.getString(R.string.annotation_reading_pair, "海", "うみ")
            click(pair)
            frames()
            assertEquals(listOf("海", "うみ"), inputs())
            close(button = null, title = activity.getString(R.string.annotation_edit_reading))
            assertEquals(1, changes.size)

            click("${activity.getString(R.string.common_delete)} $pair")
            frames()
            close(R.string.common_delete, activity.getString(R.string.annotation_delete_reading), summary = "海")
            assertEquals(listOf(mapOf("海" to "うみ"), emptyMap()), changes)
        }
    }

    private fun checkValue(engine: UiEngine) {
        var show by mutableStateOf(false)
        var initial by mutableStateOf("")
        var dismissed = 0
        val saved = mutableListOf<String>()
        val title = "Download dictionary"
        withDialogs(engine, content = {
            SettingsValueDialog(
                show = show,
                title = title,
                initialValue = initial,
                hint = "URL",
                invalidMessage = "Invalid URL",
                keyboardType = KeyboardType.Uri,
                parseValue = { input -> input.takeIf { it.startsWith("https://") } },
                onDismiss = {
                    dismissed++
                    show = false
                },
                onSave = { saved.add(it) },
            )
        }) {
            show = true
            frames()
            type("https://example.org/first")
            initial = "https://example.org/refreshed"
            frames(4)
            assertEquals(listOf("https://example.org/first"), inputs())
            close(R.string.cancel, title)
            assertEquals(1, dismissed)
            assertTrue(saved.isEmpty())

            show = true
            frames()
            assertEquals(listOf(initial), inputs())
            val url = "https://example.org/second"
            type(url)
            close(R.string.confirm, title)
            assertEquals(listOf(url), saved)
            assertEquals(2, dismissed)
        }
    }

    private lateinit var activity: ComponentActivity
    private lateinit var root: ComposeView
    private lateinit var engine: UiEngine
    private val clock = BroadcastFrameClock()
    private var nanos = 0L

    private fun close(button: Int?, title: String, summary: String? = null) {
        val before = inputs()
        val duplicate = activity.getString(R.string.duplicate_item)
        val hadDuplicate = duplicate in texts()
        assertTrue("Missing $title before dismissal", title in texts())
        if (button != null) {
            click(activity.getString(button))
        } else {
            val window = ShadowDialog.getShownDialogs().lastOrNull { it.isShowing }
            if (window == null) {
                activity.onBackPressedDispatcher.onBackPressed()
            } else {
                window.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK))
                window.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK))
            }
        }
        // Miuix keeps both OverlayDialog and WindowDialog composed until their exit finishes.
        if (engine == UiEngine.MIUIX) {
            frames(3)
            assertTrue("Removed $title before the exit finished", title in texts())
            assertEquals(before, inputs())
            if (summary != null) assertTrue(summary in texts())
            assertEquals(hadDuplicate, duplicate in texts())
        }
        frames()
        assertFalse("Still showing $title after dismissal", title in texts())
        assertTrue(inputs().isEmpty())
    }

    private fun nodes() = (listOf(root) + ShadowDialog.getShownDialogs().filter { it.isShowing }
        .mapNotNull { it.window?.decorView as? ViewGroup })
        .flatMap { it.descendants.filterIsInstance<ViewRootForTest>().toList() }
        .flatMap { it.semanticsOwner.getAllSemanticsNodes(mergingEnabled = false) }

    private fun texts() = nodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text }

    private fun fields() = nodes().filter { SemanticsActions.SetText in it.config }.sortedBy { it.boundsInRoot.top }

    private fun inputs() = fields().map { it.config[SemanticsProperties.EditableText].text }

    private fun type(vararg values: String) {
        val fields = fields()
        assertEquals(values.size, fields.size)
        fields.zip(values.toList()).forEach { (node, value) ->
            assertTrue(node.config[SemanticsActions.SetText].action!!.invoke(AnnotatedString(value)))
        }
        frames(4)
        assertEquals(values.toList(), inputs())
    }

    private fun click(label: String) {
        val node = nodes().lastOrNull {
            it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { value -> value.text == label } ||
                label in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
        } ?: error("Missing $label in " + texts())
        val button = generateSequence(node) { it.parent }.first { SemanticsActions.OnClick in it.config }
        assertTrue(button.config[SemanticsActions.OnClick].action!!.invoke())
    }

    private fun frames(count: Int = 36) {
        repeat(count) {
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

    private fun withDialogs(engine: UiEngine, content: @Composable () -> Unit, test: () -> Unit) {
        this.engine = engine
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        activity = controller.get()
        root = ComposeView(activity)
        val scope = CoroutineScope(Dispatchers.Main.immediate + clock)
        val recomposer = Recomposer(scope.coroutineContext)
        try {
            scope.launch { recomposer.runRecomposeAndApplyChanges() }
            root.setParentCompositionContext(recomposer)
            root.setContent {
                CompositionLocalProvider(LocalUiEngine provides engine) {
                    when (engine) {
                        UiEngine.SALT -> LyricoSaltTheme(ThemeMode.DARK, Color.Blue, false, ripple(), content)
                        UiEngine.MIUIX -> LyricoMiuixTheme(ThemeMode.LIGHT, null, false) {
                            Scaffold(popupHost = { MiuixPopupHost() }) { MiuixBackdropContent { content() } }
                        }
                    }
                }
            }
            activity.setContentView(root)
            frames()
            test()
        } finally {
            root.disposeComposition()
            recomposer.cancel()
            scope.cancel()
            controller.pause().stop().destroy()
        }
    }
}
