package com.lonx.lyrico.ui.components.dialog

import android.os.Looper
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.material3.ripple
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.core.view.descendants
import com.lonx.lyrico.data.settings.ThemeMode
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.effect.MiuixBackdropContent
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.lonx.lyrico.ui.theme.LyricoMiuixTheme
import com.lonx.lyrico.ui.theme.LyricoSaltTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowDialog
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils.Companion.MiuixPopupHost
import java.util.concurrent.TimeUnit

/** Covers the activity's Miuix overlay host and separate Android dialog windows. */
internal class DialogTestHost(
    val engine: UiEngine,
    val activity: ComponentActivity,
    private val root: ComposeView,
    private val clock: BroadcastFrameClock,
) {
    private var nanos = 0L

    private fun nodes() = (listOf(root) + ShadowDialog.getShownDialogs().filter { it.isShowing }
        .mapNotNull { it.window?.decorView as? ViewGroup })
        .flatMap { it.descendants.filterIsInstance<ViewRootForTest>().toList() }
        .flatMap { it.semanticsOwner.getAllSemanticsNodes(mergingEnabled = false) }

    fun texts() = nodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text }

    private fun fields() = nodes().filter { SemanticsActions.SetText in it.config }.sortedBy { it.boundsInRoot.top }

    fun inputs() = fields().map { it.config[SemanticsProperties.EditableText].text }

    fun type(vararg values: String) {
        val fields = fields()
        assertEquals(values.size, fields.size)
        fields.zip(values.toList()).forEach { (node, value) ->
            assertTrue(node.config[SemanticsActions.SetText].action!!.invoke(AnnotatedString(value)))
        }
        frames(4)
        assertEquals(values.toList(), inputs())
    }

    fun pressBack() {
        val window = ShadowDialog.getShownDialogs().lastOrNull { it.isShowing }
        if (window == null) {
            activity.onBackPressedDispatcher.onBackPressed()
        } else {
            window.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK))
            window.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK))
        }
    }

    fun findLabel(label: String) = nodes().lastOrNull {
        it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { value -> value.text == label } ||
            label in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
    } ?: error("Missing $label in " + texts())

    fun click(label: String) {
        val button = generateSequence(findLabel(label)) { it.parent }.first { SemanticsActions.OnClick in it.config }
        assertTrue(button.config[SemanticsActions.OnClick].action!!.invoke())
    }

    fun swipe(start: Float, end: Float, y: Float) {
        val down = SystemClock.uptimeMillis()
        fun touch(action: Int, x: Float) {
            val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x, y, 0)
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            root.dispatchTouchEvent(event)
            event.recycle()
            frames(1)
        }
        touch(MotionEvent.ACTION_DOWN, start)
        repeat(10) { touch(MotionEvent.ACTION_MOVE, start + (end - start) * (it + 1) / 10f) }
        touch(MotionEvent.ACTION_UP, end)
        frames()
    }

    fun frames(count: Int = 36) {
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
}

internal fun withDialogs(
    engine: UiEngine,
    content: @Composable () -> Unit,
    test: DialogTestHost.() -> Unit,
) {
    val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
    val activity = controller.get()
    val root = ComposeView(activity)
    val clock = BroadcastFrameClock()
    val host = DialogTestHost(engine, activity, root, clock)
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
        host.frames()
        host.test()
    } finally {
        root.disposeComposition()
        recomposer.cancel()
        scope.cancel()
        controller.pause().stop().destroy()
    }
}
