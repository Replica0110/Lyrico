package com.lonx.lyrico.ui.components.message

import android.app.Application
import android.content.ClipboardManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ripple
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.ThemeMode
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.lonx.lyrico.ui.theme.LyricoMiuixTheme
import com.lonx.lyrico.ui.theme.LyricoSaltTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TopMessageTest {
    @Test
    @Config(sdk = [28, 35])
    fun miuixLight() = checkHost(UiEngine.MIUIX, ThemeMode.LIGHT)

    @Test
    @Config(sdk = [28, 35])
    fun miuixDark() = checkHost(UiEngine.MIUIX, ThemeMode.DARK)

    @Test
    @Config(sdk = [28, 35])
    fun saltLight() = checkHost(UiEngine.SALT, ThemeMode.LIGHT)

    @Test
    @Config(sdk = [28, 35])
    fun saltDark() = checkHost(UiEngine.SALT, ThemeMode.DARK)

    @Test
    fun queuedUpdatesAndDismissalsBelongToOneOccurrence() {
        val state = TopMessageState()
        val sameMessage = TopMessage("Waiting")
        val first = state.show(sameMessage)
        val second = state.show(sameMessage)
        val third = state.show(sameMessage)
        val ready = TopMessage("Ready")
        assertTrue(third.update(ready))
        second.dismiss()
        assertSame(first, state.visible.firstOrNull())
        assertSame(sameMessage, first.message)
        first.dismiss()
        assertSame(third, state.visible.firstOrNull())
        assertSame(ready, third.message)
        assertTrue(!second.update(ready))
        third.dismiss()
        assertNull(state.visible.firstOrNull())
    }

    @Test
    fun repeatedHintsCoalesceButTasksKeepSeparateHandles() {
        val state = TopMessageState()
        repeat(8) { state.copied("Copied") }
        assertEquals(1, state.visible.size)
        val one = state.show("Installing", MessageKind.Progress)
        val two = state.show("Installing", MessageKind.Progress)
        assertEquals(listOf(one, two), state.visible.drop(1))
    }

    @Test
    fun foldedTasksKeepTheirHandlesAndTimedResultsGetAFullTurn() {
        val state = TopMessageState()
        var dismissed = 0
        val task = state.show(TopMessage("Importing", MessageKind.Progress)) { dismissed++ }
        val b = state.show(TopMessage("B", durationMillis = null))
        val c = state.show(TopMessage("C", durationMillis = null))
        val d = state.show("D")
        assertEquals(listOf(task), state.folded)
        assertEquals(listOf(b, c, d), state.visible)
        task.update(TopMessage("Importing 80%", MessageKind.Progress))
        assertEquals("Importing 80%", state.folded.single().message.text)
        val e = state.show("E")
        val f = state.show("F")
        assertEquals(listOf(task, b, c), state.folded)
        task.update(TopMessage("Imported", MessageKind.Success))
        assertEquals(listOf(b, c), state.folded)
        assertEquals(listOf(d, e, f), state.visible)
        d.dismiss()
        assertEquals(listOf(e, f, task), state.visible)
        assertEquals(0, dismissed)
        task.dismiss()
        task.dismiss()
        assertEquals(1, dismissed)
        assertEquals(listOf(c, e, f), state.visible)
        f.dismiss()
        assertEquals(listOf(b, c, e), state.visible)
        assertTrue(state.folded.isEmpty())
    }

    @Test
    fun aSingleSlotCannotBeBlockedByRepeatedPersistentMessages() {
        val state = TopMessageState(maxVisible = 1)
        val items = List(12) { state.show(TopMessage("Item $it", durationMillis = null)) }
        assertEquals(items.dropLast(1), state.folded)
        assertEquals(items.last(), state.visible.single())
        items[2].dismiss()
        assertTrue(items[2] !in state.folded)
        items.last().dismiss()
        assertEquals(items[10], state.visible.single())
        val incoming = state.show("Ready")
        assertEquals(incoming, state.visible.single())
        incoming.dismiss()
        assertEquals(items[10], state.visible.single())
    }

    private fun checkContrast(root: ComposeView, bounds: Rect, theme: ThemeMode) {
        val bitmap = Bitmap.createBitmap(root.width, bounds.bottom.toInt() + 1, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bitmap))
        val surface = Color(bitmap.getPixel(bounds.left.toInt() + 6, bounds.center.y.toInt()))
        assertEquals("A software canvas must have an opaque surface", 1f, surface.alpha, 0.01f)
        if (theme == ThemeMode.LIGHT) assertTrue(surface.luminance() > 0.8f)
        else assertTrue(surface.luminance() < 0.2f)
        // Sample the middle of the plain text message, away from the rounded corners and shadow.
        var low = 1f
        var high = 0f
        for (y in bounds.top.toInt() + 6 until bounds.bottom.toInt() - 6) {
            for (x in bounds.left.toInt() + 10 until bounds.right.toInt() - 10) {
                val luminance = Color(bitmap.getPixel(x, y)).luminance()
                low = minOf(low, luminance)
                high = maxOf(high, luminance)
            }
        }
        assertTrue("Text must contrast with the message surface", (high + 0.05f) / (low + 0.05f) >= 4.5f)
    }

    private fun checkHost(engine: UiEngine, theme: ThemeMode) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val root = ComposeView(controller.get())
        val clock = BroadcastFrameClock()
        val scope = CoroutineScope(Dispatchers.Main.immediate + clock)
        val recomposer = Recomposer(scope.coroutineContext)
        lateinit var state: TopMessageState
        var pageTaps = 0
        var barHeight by mutableStateOf(82.dp)
        var nanos = 0L
        fun settle() {
            repeat(24) {
                Snapshot.sendApplyNotifications()
                shadowOf(Looper.getMainLooper()).idleFor(16, TimeUnit.MILLISECONDS)
                clock.sendFrame(nanos)
                nanos += 50_000_000L
                shadowOf(Looper.getMainLooper()).idle()
                root.measure(
                    View.MeasureSpec.makeMeasureSpec(360, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY),
                )
                root.layout(0, 0, 360, 800)
                (root.getChildAt(0) as ViewRootForTest).measureAndLayoutForTest()
            }
        }
        fun nodes() = (root.getChildAt(0) as ViewRootForTest).semanticsOwner
            .getAllSemanticsNodes(mergingEnabled = false)
        fun texts() = nodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text }
        fun buttons() = nodes().filter { it.config.getOrNull(SemanticsActions.OnClick) != null }
            .sortedBy { it.boundsInRoot.center.x }
        fun tapButton(index: Int) {
            assertTrue(buttons()[index].config[SemanticsActions.OnClick].action!!.invoke())
        }
        fun touch(point: Offset) {
            val now = SystemClock.uptimeMillis()
            for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
                val event = MotionEvent.obtain(now, now, action, point.x, point.y, 0)
                try {
                    root.dispatchTouchEvent(event)
                } finally {
                    event.recycle()
                }
            }
        }
        fun touchButton(index: Int) = touch(buttons()[index].boundsInRoot.center)
        fun touchText(label: String) = touch(nodes().single { node ->
            node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == label } == true
        }.boundsInRoot.center)
        try {
            scope.launch { recomposer.runRecomposeAndApplyChanges() }
            root.setParentCompositionContext(recomposer)
            root.setContent {
                LyricoMiuixTheme(theme, null, false) {
                    LyricoSaltTheme(theme, Color.Blue, false, ripple()) {
                        CompositionLocalProvider(LocalUiEngine provides engine) {
                            TopMessageHost {
                                state = LocalTopMessages.current
                                Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { pageTaps++ } })
                                if (barHeight > 0.dp) Box(Modifier.messageTopBar().height(barHeight))
                            }
                        }
                    }
                }
            }
            controller.get().setContentView(root)
            settle()
            state.show("Copied")
            settle()
            assertEquals(listOf("Copied"), texts())
            val compact = nodes().single { it.config.getOrNull(SemanticsProperties.LiveRegion) != null }
            assertEquals(90f, compact.boundsInRoot.top, 1f)
            val compactHeight = compact.boundsInRoot.height
            checkContrast(root, compact.boundsInRoot, theme)
            assertTrue(compact.boundsInRoot.width < 140f)
            assertTrue(compact.boundsInRoot.height < 50f)
            assertTrue(nodes().none { it.config.getOrNull(SemanticsProperties.ContentDescription) != null })
            barHeight = 137.dp
            settle()
            assertEquals(145f, compact.boundsInRoot.top, 1f)
            barHeight = 0.dp
            tapButton(0)
            assertNull(state.visible.firstOrNull())
            settle()

            val progress = TopMessage("Installing", MessageKind.Progress)
            var dismissed = 0
            val handle = state.show(progress) { dismissed++ }
            settle()
            assertTrue("Installing" in texts())
            val card = nodes().single { it.config.getOrNull(SemanticsProperties.LiveRegion) != null }
            assertEquals(180f, card.boundsInRoot.center.x, 1f)
            assertTrue(card.boundsInRoot.top in 64f..100f)
            val messageStart = Offset(card.boundsInRoot.center.x, card.boundsInRoot.top)
            val result = TopMessage(
                text = "Installed",
                kind = MessageKind.Success,
                detail = "Dictionary",
                icon = LucideIcons.FileDown,
                durationMillis = null,
                showCloseButton = false,
            ) { current ->
                TopMessageButton("Done", onClick = current::dismiss)
            }
            assertTrue(handle.update(result))
            settle()
            assertTrue(texts().containsAll(listOf("Installed", "Dictionary", "Done")))
            assertTrue("Installing" !in texts())
            assertSame(result, state.visible.firstOrNull()?.message)
            assertEquals(1, buttons().size)
            assertEquals(0, dismissed)
            tapButton(0)
            handle.dismiss()
            assertEquals(1, dismissed)
            assertTrue(!handle.update(progress))

            val reason = "Save failed. ".repeat(9)
            val error = state.show(TopMessage(
                text = reason,
                kind = MessageKind.Error,
                durationMillis = null,
                showCloseButton = true,
                maxLines = 4,
                action = { CopyMessageButton(reason) },
            ))
            settle()
            assertEquals(listOf(reason), texts())
            val persistent = nodes().single { it.config.getOrNull(SemanticsProperties.LiveRegion) != null }
            assertTrue(persistent.boundsInRoot.left >= 16f && persistent.boundsInRoot.right <= 344f)
            assertTrue(persistent.boundsInRoot.height > compactHeight)
            assertEquals(2, buttons().size)
            touchButton(0)
            settle()
            val clipboard = controller.get().getSystemService(ClipboardManager::class.java)
            assertEquals(reason, clipboard.primaryClip?.getItemAt(0)?.text?.toString())
            val copied = controller.get().getString(R.string.msg_copied_to_clipboard)
            assertTrue(nodes().any { it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(copied) == true })
            assertSame(error, state.visible.firstOrNull())
            val next = state.show(TopMessage("Next", durationMillis = 1800L, showCloseButton = true))
            touchButton(1)
            settle()
            assertSame(next, state.visible.firstOrNull())
            assertEquals(1, buttons().size)

            // Pass the original deadline, then reach the replacement's own deadline.
            next.update(TopMessage("Updated", icon = null, durationMillis = 3000L))
            settle()
            shadowOf(Looper.getMainLooper()).idleFor(1500, TimeUnit.MILLISECONDS)
            assertSame(next, state.visible.firstOrNull())
            assertEquals(listOf("Updated"), texts())
            shadowOf(Looper.getMainLooper()).idleFor(1500, TimeUnit.MILLISECONDS)
            settle()
            assertNull(state.visible.firstOrNull())
            settle()
            assertTrue(texts().isEmpty())
            assertEquals(0, pageTaps)
            touch(messageStart)
            settle()
            assertEquals("Dismissed messages must release page touches", 1, pageTaps)

            val first = state.show(TopMessage("First", durationMillis = 6000L))
            val middle = state.show(TopMessage("Middle", durationMillis = 5000L))
            val last = state.show(TopMessage("Last", durationMillis = 5000L))
            val waiting = state.show(TopMessage("Waiting", durationMillis = 1500L))
            fun rows() = nodes().filter { it.config.getOrNull(SemanticsProperties.LiveRegion) != null }
                .map { it.boundsInRoot }.sortedBy { it.top }
            settle()
            assertEquals(listOf("First", "Middle", "Last"), texts())
            val positions = rows()
            assertEquals(3, positions.size)
            assertTrue(positions.zipWithNext().all { (a, b) -> a.bottom < b.top })
            assertTrue(positions.all { kotlin.math.abs(it.center.x - 180f) <= 1f })
            shadowOf(Looper.getMainLooper()).idleFor(1600, TimeUnit.MILLISECONDS)
            middle.dismiss()
            settle()
            assertEquals(listOf(first, last, waiting), state.visible)
            assertEquals(listOf("First", "Last", "Waiting"), texts())
            assertEquals(positions[1].top, rows()[1].top, 1f)
            shadowOf(Looper.getMainLooper()).idleFor(1500, TimeUnit.MILLISECONDS)
            settle()
            assertEquals(listOf(first, last), state.visible)
            first.dismiss()
            last.dismiss()
            settle()

            val detail = "Full error details"
            var closed = 0
            val a = state.show(TopMessage(
                "A", durationMillis = null, action = { CopyMessageButton(detail) },
            )) { closed++ }
            val b = state.show(TopMessage("B", durationMillis = null))
            val c = state.show(TopMessage("C", durationMillis = null))
            settle()
            val d = state.show(TopMessage("D", durationMillis = 5000L))
            settle()
            val pending = root.resources.getQuantityString(R.plurals.message_pending_count, 1, 1)
            val collapse = root.resources.getString(R.string.message_collapse)
            assertEquals(listOf(pending, "B", "C", "D"), texts())
            assertEquals(0, closed)
            touchText(pending)
            settle()
            assertEquals(listOf(collapse, "A", "B", "C", "D"), texts())
            val copy = root.resources.getString(android.R.string.copy)
            touch(nodes().single {
                it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(copy) == true
            }.boundsInRoot.center)
            settle()
            assertEquals(detail, clipboard.primaryClip?.getItemAt(0)?.text?.toString())
            touchText(collapse)
            settle()
            assertEquals(listOf(pending, "B", "C", "D"), texts())
            assertEquals(0, closed)
            shadowOf(Looper.getMainLooper()).idleFor(3700, TimeUnit.MILLISECONDS)
            settle()
            assertTrue(d !in state.visible)
            assertEquals(listOf(a, b, c), state.visible)
            assertEquals(listOf("A", "B", "C"), texts())
            assertTrue(rows().zipWithNext().all { (upper, lower) -> upper.bottom < lower.top })
            val more = state.show(TopMessage("E", durationMillis = null))
            settle()
            touchText(pending)
            settle()
            val close = root.resources.getString(R.string.action_close)
            touch(nodes().filter {
                it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(close) == true
            }.minBy { it.boundsInRoot.top }.boundsInRoot.center)
            settle()
            assertEquals(1, closed)
            assertEquals(listOf(b, c, more), state.visible)
            assertEquals(listOf("B", "C", "E"), texts())
            assertTrue(state.folded.isEmpty())
        } finally {
            root.disposeComposition()
            recomposer.cancel()
            scope.cancel()
            controller.pause().stop().destroy()
        }
    }
}
