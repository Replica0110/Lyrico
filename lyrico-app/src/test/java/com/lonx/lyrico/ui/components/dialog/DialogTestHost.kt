package com.lonx.lyrico.ui.components.dialog

import android.os.Build
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.core.view.descendants
import com.lonx.lyrico.data.settings.ThemeMode
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.ComposeTestHost
import com.lonx.lyrico.ui.components.effect.LocalUiAppearance
import com.lonx.lyrico.ui.components.effect.MiuixBackdropContent
import com.lonx.lyrico.ui.components.effect.forPlatform
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.lonx.lyrico.ui.theme.LyricoMiuixTheme
import com.lonx.lyrico.ui.theme.LyricoSaltTheme
import com.lonx.lyrico.ui.withComposeHost
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.robolectric.shadows.ShadowDialog
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils.Companion.MiuixPopupHost

/** Covers the activity's Miuix overlay host and separate Android dialog windows. */
internal class DialogTestHost(
    val engine: UiEngine,
    private val host: ComposeTestHost,
) {
    val activity get() = host.activity

    fun nodes(includeMenu: Boolean = false): List<SemanticsNode> {
        // Salt 菜单在单独的 Popup 窗口，Miuix 菜单在页面内。
        val windows = if (includeMenu && engine == UiEngine.SALT) {
            WindowInspector.getGlobalWindowViews().filterIsInstance<ViewGroup>()
        } else {
            listOf(host.root) + ShadowDialog.getShownDialogs().filter { it.isShowing }
                .mapNotNull { it.window?.decorView as? ViewGroup }
        }
        return windows.flatMap { it.descendants.filterIsInstance<ViewRootForTest>().toList() }
            .flatMap { it.semanticsOwner.getAllSemanticsNodes(mergingEnabled = false) }
    }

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

    fun click(label: String) = click(findLabel(label))

    fun click(node: SemanticsNode) {
        val button = generateSequence(node) { it.parent }.first { SemanticsActions.OnClick in it.config }
        assertTrue(button.config[SemanticsActions.OnClick].action!!.invoke())
    }

    fun <T> hold(label: String, whilePressed: DialogTestHost.() -> T): T {
        val center = findLabel(label).boundsInRoot.center
        host.touch(MotionEvent.ACTION_DOWN, center.x, center.y)
        return try {
            whilePressed()
        } finally {
            host.touch(MotionEvent.ACTION_UP, center.x, center.y)
        }
    }

    fun swipe(start: Float, end: Float, y: Float) {
        host.touch(MotionEvent.ACTION_DOWN, start, y)
        repeat(10) { host.touch(MotionEvent.ACTION_MOVE, start + (end - start) * (it + 1) / 10f, y) }
        host.touch(MotionEvent.ACTION_UP, end, y)
        frames()
    }

    fun frames(count: Int = 36) = repeat(count) { host.frame() }
}

internal fun withDialogs(
    engine: UiEngine,
    appearance: UiAppearanceSettings = UiAppearanceSettings(),
    content: @Composable () -> Unit,
    test: DialogTestHost.() -> Unit,
) = withComposeHost(width = 360, height = 800, frameMillis = 32) {
    setContent {
        CompositionLocalProvider(
            LocalUiEngine provides engine,
            LocalUiAppearance provides appearance.forPlatform(Build.VERSION.SDK_INT),
        ) {
            when (engine) {
                UiEngine.SALT -> LyricoSaltTheme(ThemeMode.DARK, Color.Blue, false, ripple(), content)
                UiEngine.MIUIX -> LyricoMiuixTheme(ThemeMode.LIGHT, null, false) {
                    Scaffold(popupHost = { MiuixPopupHost() }) { MiuixBackdropContent { content() } }
                }
            }
        }
    }
    val host = DialogTestHost(engine, this)
    host.frames()
    host.test()
}
