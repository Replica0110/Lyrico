package com.lonx.lyrico.ui.components.sheet

import android.app.Application
import android.app.Dialog
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.ViewGroup
import android.view.WindowManager
import android.window.OnBackInvokedCallback
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.ripple
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import com.lonx.lyrico.data.settings.ThemeMode
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.message.LocalMessageWindows
import com.lonx.lyrico.ui.components.message.TopMessage
import com.lonx.lyrico.ui.components.message.TopMessageHost
import com.lonx.lyrico.ui.components.message.TopMessageState
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.lonx.lyrico.ui.theme.LyricoSaltTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowApplication
import org.robolectric.shadows.ShadowDialog
import java.util.concurrent.TimeUnit

private const val SETTLE_FRAMES = 24

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SaltSheetTest {
    @Test
    @Config(sdk = [28, 35])
    fun backKeyReturnsToListBeforeDismissing() = checkBack(::pressBack)

    @Test
    fun backGestureReturnsToListBeforeDismissing() {
        ShadowApplication.setEnableOnBackInvokedCallback(true)
        checkBack { dialog ->
            // Invoke the callback selected by the dialog window, not the activity.
            val dispatcher = requireNotNull(dialog.window?.decorView?.findOnBackInvokedDispatcher())
            val top = dispatcher.javaClass.getMethod("getTopCallback").invoke(dispatcher)
            (top as OnBackInvokedCallback).onBackInvoked()
        }
    }

    private fun checkBack(back: (Dialog) -> Unit) {
        var detail by mutableStateOf(false)
        var dismissals by mutableStateOf(0)
        var renderedDetail = false
        withSheets(content = {
            ActionBottomSheet(show = dismissals == 0, onDismissRequest = { dismissals++ }) {
                val inDetail = detail
                SideEffect { renderedDetail = inDetail }
                BackHandler(enabled = inDetail) { detail = false }
                BasicText(if (inDetail) "Detail" else "List")
            }
        }) { settle ->
            val dialog = currentDialog()
            detail = true
            settle()
            assertTrue(renderedDetail)
            back(dialog)
            settle()
            assertEquals(0, dismissals)
            assertFalse(detail)
            assertFalse(renderedDetail)
            assertSame(dialog, currentDialog())
            back(dialog)
            settle()
            assertEquals(1, dismissals)
            assertFalse(dialog.isShowing)
        }
    }

    @Test
    fun openingSettingsAndGoingBackRestoresPreviewWithoutDismissingIt() {
        var preview by mutableStateOf(true)
        var settings by mutableStateOf(false)
        var finished = 0
        var draft = "original"
        var displayed = ""
        withSheets(content = {
            ActionBottomSheet(
                show = preview,
                onDismissRequest = { preview = false },
                onDismissFinished = { finished++ },
            ) {
                val saved = rememberSaveable { draft }
                SideEffect { displayed = saved }
                BasicText(saved)
            }
            SaltBottomSheet(show = settings, onDismissRequest = { settings = false }) {
                SideEffect { displayed = "settings" }
                BasicText("settings")
            }
        }) { settle ->
            val first = currentDialog()
            assertEquals("original", displayed)
            draft = "reset"
            settings = true
            settle()
            assertFalse(first.isShowing)
            assertEquals("settings", displayed)
            assertEquals(0, finished)
            pressBack(currentDialog())
            settle()
            assertFalse(settings)
            assertTrue(preview)
            assertEquals("original", displayed)
            assertEquals(0, finished)
            pressBack(currentDialog())
            settle()
            assertFalse(preview)
            assertEquals(1, finished)
        }
    }

    @Test
    fun restoredEditorReceivesBackBeforeItsSheet() {
        var editor by mutableStateOf(true)
        var show by mutableStateOf(true)
        withSheets(content = {
            ActionBottomSheet(show = show, onDismissRequest = { show = false }) {
                YesNoDialog(
                    show = editor,
                    title = "Edit subscription",
                    onDismissRequest = { editor = false },
                    onConfirm = {},
                )
                BasicText("Subscriptions")
            }
        }) { settle ->
            pressBack(currentDialog())
            settle()
            assertFalse(editor)
            assertTrue(show)
            val sheet = ShadowDialog.getShownDialogs().single { it.isShowing }
            pressBack(sheet)
            settle()
            assertFalse(show)
        }
    }

    @Test
    fun clearingProgressDoesNotReplaceTheLastValueDuringExit() {
        var progress by mutableStateOf(1)
        var displayed = 0
        withSheets(content = {
            SaltBottomSheet(show = progress > 0, onDismissRequest = { progress = 0 }) {
                val value = rememberSheetValue(progress > 0, progress)
                SideEffect { displayed = value }
                BasicText("Done: $value")
            }
        }) { settle ->
            val dialog = currentDialog()
            progress = 3
            settle()
            assertEquals(3, displayed)
            pressBack(dialog)
            settle()
            assertEquals(0, progress)
            assertEquals(3, displayed)
            assertFalse(dialog.isShowing)
        }
    }

    @Test
    fun replacingConfigurationWithProgressKeepsInputOffTheBackground() {
        var running by mutableStateOf(false)
        withSheets(
            content = {
                SaltBottomSheet(show = !running, onDismissRequest = {}) { BasicText("Configuration") }
                SaltBottomSheet(show = running, allowDismiss = false, onDismissRequest = {}) {
                    BasicText("Progress")
                }
            },
            afterFrame = {
                if (running) {
                    val blocked = ShadowDialog.getShownDialogs().any { dialog ->
                        val flags = requireNotNull(dialog.window).attributes.flags
                        dialog.isShowing && flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE == 0
                    }
                    assertTrue("The background must not receive focus during the handoff", blocked)
                }
            },
        ) { settle ->
            val first = currentDialog()
            running = true
            settle()
            assertFalse(first.isShowing)
            currentDialog()
        }
    }

    @Test
    fun tappingOutsideDismissesTheSheetWithoutNavigatingInsideIt() {
        var show by mutableStateOf(true)
        var backs = 0
        withSheets(content = {
            SaltBottomSheet(show = show, onDismissRequest = { show = false }) {
                BackHandler { backs++ }
                BasicText("Detail")
            }
        }) { settle ->
            val dialog = currentDialog()
            tapScrim(dialog)
            settle()
            assertFalse(show)
            assertFalse(dialog.isShowing)
            assertEquals(0, backs)
        }
    }

    @Test
    fun lockedProgressIgnoresBackAndFinishesAfterProgrammaticClose() {
        var show by mutableStateOf(false)
        var finished = 0
        var dismissed = 0
        withSheets(content = {
            ActionBottomSheet(
                show = show,
                allowDismiss = false,
                title = "Export",
                groupContent = true,
                onDismissRequest = { dismissed++ },
                onDismissFinished = { finished++ },
                saltFooter = { SheetProgressAction(true, {}, {}) },
            ) {
                BasicText("Working")
            }
        }) { settle ->
            assertEquals(0, finished)
            show = true
            settle()
            val dialog = currentDialog()
            pressBack(dialog)
            settle()
            tapScrim(dialog)
            settle()
            assertEquals(0, dismissed)
            assertSame(dialog, currentDialog())
            show = false
            settle()
            assertEquals(0, dismissed)
            assertEquals(1, finished)
            assertFalse(dialog.isShowing)
        }
    }

    @Test
    @Config(sdk = [28, 35])
    fun sheetMessagesStayCenteredUntilTheLastExitFinishes() {
        val messages = TopMessageState()
        data class Frame(val alpha: Int, val centerY: Int)
        val frames = mutableListOf<Frame>()
        var overlay: ComposeView? = null
        var scrimTaps = 0
        var show by mutableStateOf(true)
        withSheets(
            content = {
                TopMessageHost(messages) {
                    SaltBottomSheet(show = show, onDismissRequest = { scrimTaps++ }) { BasicText("Details") }
                }
            },
            afterFrame = frame@{
                val content = ShadowDialog.getLatestDialog()?.window?.findViewById<ViewGroup>(android.R.id.content)
                    ?: return@frame
                overlay = content.getChildAt(content.childCount - 1) as? ComposeView
                val view = overlay ?: return@frame
                if (view.width == 0 || view.height == 0) return@frame
                val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                view.draw(Canvas(bitmap))
                val vertical = IntArray(bitmap.height) { bitmap.getPixel(bitmap.width / 2, it) ushr 24 }
                val alpha = vertical.max()
                if (alpha > 8) {
                    // Find the middle of the card even during a partial fade.
                    val top = vertical.indexOfFirst { it > alpha / 2 }
                    val bottom = vertical.indexOfLast { it > alpha / 2 }
                    val y = (top + bottom) / 2
                    val horizontal = IntArray(bitmap.width) { bitmap.getPixel(it, y) ushr 24 }
                    val left = horizontal.indexOfFirst { it > alpha / 2 }
                    val right = horizontal.indexOfLast { it > alpha / 2 }
                    assertEquals(content.width / 2f, view.left + (left + right) / 2f, 2f)
                    if (alpha == 255) {
                        assertTrue(horizontal[left - 2] in 1..63)
                        assertTrue(horizontal[right + 2] in 1..63)
                    }
                    frames += Frame(alpha, y)
                }
                bitmap.recycle()
            },
        ) { settle ->
            val handle = messages.show(TopMessage("Installed", detail = "Dictionary", durationMillis = null))
            settle()
            val shown = frames.last()
            assertEquals(255, shown.alpha)
            assertTrue(frames.any { it.alpha in 9..254 && it.centerY < shown.centerY })
            val dialog = currentDialog()
            tapDialog(dialog, 8f, shown.centerY.toFloat())
            settle()
            assertEquals(1, scrimTaps)
            assertSame(handle, messages.visible.single())
            frames.clear()
            handle.update(TopMessage("A longer status update", durationMillis = null, showCloseButton = false))
            settle()
            assertEquals("The message must remain visible on every update frame", SETTLE_FRAMES, frames.size)
            assertTrue("Updating a visible message must not fade it", frames.all { it.alpha == 255 })
            val updated = frames.last()
            frames.clear()
            tapDialog(dialog, requireNotNull(dialog.window).decorView.width / 2f, updated.centerY.toFloat())
            settle()
            assertTrue("Tapping the card should dismiss the message", messages.visible.isEmpty())
            assertTrue(frames.any { it.alpha in 9..254 && it.centerY < updated.centerY })
            assertTrue(overlay == null)
            assertEquals(1, scrimTaps)
            assertSame(dialog, currentDialog())

            // Moving an already visible message to a newly opened sheet must not replay its entrance.
            show = false
            settle()
            messages.show("Closing")
            settle()
            frames.clear()
            show = true
            settle()
            assertTrue(overlay != null)
            assertTrue(frames.isNotEmpty() && frames.all { it.alpha == 255 })
        }
    }

    @Test
    fun messagesFollowTheFrontWindowWithoutRestartingTheTimer() {
        val messages = TopMessageState()
        var show by mutableStateOf(false)
        var windowCount = 0
        withSheets(content = {
            TopMessageHost(messages) {
                val windows = checkNotNull(LocalMessageWindows.current)
                windowCount = windows.size
                SaltBottomSheet(show = show, onDismissRequest = { show = false }) {
                    BasicText("Song details")
                }
            }
        }) { settle ->
            val active = messages.show(TopMessage("Copied", durationMillis = 5000L))
            settle()
            show = true
            settle()
            assertEquals(1, windowCount)
            assertSame(active, messages.visible.single())
            shadowOf(Looper.getMainLooper()).idleFor(2200, TimeUnit.MILLISECONDS)
            pressBack(currentDialog())
            settle()
            assertEquals(0, windowCount)
            assertSame(active, messages.visible.single())
            shadowOf(Looper.getMainLooper()).idleFor(2400, TimeUnit.MILLISECONDS)
            settle()
            assertTrue(messages.visible.isEmpty())
        }
    }

    private fun currentDialog(): Dialog = requireNotNull(ShadowDialog.getLatestDialog()).also {
        assertTrue(it.isShowing)
    }

    private fun pressBack(dialog: Dialog) {
        dialog.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK))
        dialog.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK))
    }

    private fun tapScrim(dialog: Dialog) {
        val decor = requireNotNull(dialog.window).decorView
        tapDialog(dialog, decor.width / 2f, decor.height / 4f)
    }

    private fun tapDialog(dialog: Dialog, x: Float, y: Float) {
        val now = SystemClock.uptimeMillis()
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val event = MotionEvent.obtain(now, now, action, x, y, 0)
            try {
                dialog.dispatchTouchEvent(event)
            } finally {
                event.recycle()
            }
        }
    }

    private fun withSheets(
        content: @Composable () -> Unit,
        afterFrame: () -> Unit = {},
        test: (settle: () -> Unit) -> Unit,
    ) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val root = ComposeView(controller.get())
        val clock = BroadcastFrameClock()
        val scope = CoroutineScope(Dispatchers.Main.immediate + clock)
        val recomposer = Recomposer(scope.coroutineContext)
        var nanos = 0L
        fun settle() {
            // Advance both the Compose transition and the dialog window's main looper.
            repeat(SETTLE_FRAMES) {
                Snapshot.sendApplyNotifications()
                shadowOf(Looper.getMainLooper()).idle()
                clock.sendFrame(nanos)
                nanos += 50_000_000L
                shadowOf(Looper.getMainLooper()).idleFor(16, TimeUnit.MILLISECONDS)
                afterFrame()
            }
        }
        try {
            scope.launch { recomposer.runRecomposeAndApplyChanges() }
            root.setParentCompositionContext(recomposer)
            root.setContent {
                CompositionLocalProvider(LocalUiEngine provides UiEngine.SALT) {
                    LyricoSaltTheme(ThemeMode.LIGHT, Color.Blue, false, ripple(), content)
                }
            }
            controller.get().setContentView(root)
            settle()
            test(::settle)
        } finally {
            root.disposeComposition()
            recomposer.cancel()
            scope.cancel()
            controller.pause().stop().destroy()
        }
    }
}
