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
        assertEquals(listOf(third, first), state.visible)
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
        assertEquals(listOf(two, one), state.visible.take(2))
    }

    @Test
    fun timedMessagesWaitInArrivalOrderAndAppearAtTheTop() {
        val state = TopMessageState(maxVisible = 2)
        val first = state.show("First")
        val second = state.show("Second")
        val third = state.show("Third")
        val fourth = state.show("Fourth")
        first.update(TopMessage("Updated"))
        assertEquals(listOf(second, first), state.visible)
        second.dismiss()
        assertEquals(listOf(third, first), state.visible)
        first.dismiss()
        assertEquals(listOf(fourth, third), state.visible)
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
        assertEquals(listOf(d, c, b), state.visible)
        task.update(TopMessage("Importing 80%", MessageKind.Progress))
        assertEquals("Importing 80%", state.folded.single().message.text)
        val e = state.show("E")
        val f = state.show("F")
        assertEquals(listOf(c, b, task), state.folded)
        task.update(TopMessage("Imported", MessageKind.Success))
        assertEquals(listOf(c, b), state.folded)
        assertEquals(listOf(f, e, d), state.visible)
        d.dismiss()
        assertEquals(listOf(task, f, e), state.visible)
        assertEquals(0, dismissed)
        task.dismiss()
        task.dismiss()
        assertEquals(1, dismissed)
        assertEquals(listOf(f, e, c), state.visible)
        f.dismiss()
        assertEquals(listOf(e, c, b), state.visible)
        assertTrue(state.folded.isEmpty())
    }

    @Test
    fun aSingleSlotCannotBeBlockedByRepeatedPersistentMessages() {
        val state = TopMessageState(maxVisible = 1)
        val items = List(12) { state.show(TopMessage("Item $it", durationMillis = null)) }
        assertEquals(items.dropLast(1).reversed(), state.folded)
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
        val corner = Color(bitmap.getPixel(bounds.left.toInt() + 2, bounds.top.toInt() + 2))
        assertTrue("Only the shadow should reach the rounded corner", corner.alpha < 0.5f)
        val middle = bounds.center.y.toInt()
        val shadow = bitmap.getPixel(bounds.left.toInt() - 2, middle) ushr 24
        assertTrue("The shadow should be visible outside the card", shadow in 1..63)
        for (x in bounds.left.toInt() + 2 until bounds.right.toInt() - 2) {
            assertEquals("The full card width must be opaque", 255, bitmap.getPixel(x, middle) ushr 24)
        }
        val surface = Color(bitmap.getPixel(bounds.left.toInt() + 6, middle))
        if (theme == ThemeMode.LIGHT) assertTrue(surface.luminance() > 0.8f)
        else assertTrue(surface.luminance() < 0.2f)
        // Sample inside the message, away from the rounded corners and shadow.
        var low = 1f
        var high = 0f
        for (y in bounds.top.toInt() + 6 until bounds.bottom.toInt() - 6) {
            for (x in bounds.left.toInt() + 10 until bounds.right.toInt() - 10) {
                val luminance = Color(bitmap.getPixel(x, y)).luminance()
                low = minOf(low, luminance)
                high = maxOf(high, luminance)
            }
        }
        bitmap.recycle()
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
        fun settle(afterFrame: () -> Unit = {}) {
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
                afterFrame()
            }
        }
        fun nodes() = (root.getChildAt(0) as ViewRootForTest).semanticsOwner
            .getAllSemanticsNodes(mergingEnabled = false)
        fun texts() = nodes().sortedBy { it.boundsInRoot.top }
            .flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text }
        fun singleCard() = nodes().single { it.config.getOrNull(SemanticsProperties.LiveRegion) != null }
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
        fun textBounds(label: String) = nodes().single { node ->
            node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == label } == true
        }.boundsInRoot
        fun touchText(label: String) = touch(textBounds(label).center)
        try {
            scope.launch { recomposer.runRecomposeAndApplyChanges() }
            root.setParentCompositionContext(recomposer)
            root.setContent {
                CompositionLocalProvider(LocalUiEngine provides engine) {
                    LyricoMiuixTheme(theme, null, false) {
                        LyricoSaltTheme(theme, Color.Blue, false, ripple()) {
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
            val compact = singleCard()
            assertEquals(90f, compact.boundsInRoot.top, 1f)
            val compactHeight = compact.boundsInRoot.height
            checkContrast(root, compact.boundsInRoot, theme)
            assertTrue(compact.boundsInRoot.width < 140f)
            assertTrue(compact.boundsInRoot.height < 50f)
            assertTrue(nodes().none { it.config.getOrNull(SemanticsProperties.ContentDescription) != null })
            val tops = mutableListOf<Float>()
            barHeight = 137.dp
            settle { tops += compact.boundsInRoot.top }
            assertTrue(tops.any { it in 91f..144f })
            assertTrue(tops.zipWithNext().all { (a, b) -> a <= b })
            assertEquals(145f, tops.last(), 1f)
            tops.clear()
            barHeight = 82.dp
            settle { tops += compact.boundsInRoot.top }
            assertTrue(tops.any { it in 91f..144f })
            assertTrue(tops.zipWithNext().all { (a, b) -> a >= b })
            assertEquals(90f, tops.last(), 1f)
            barHeight = 0.dp
            tapButton(0)
            assertNull(state.visible.firstOrNull())
            settle()

            // Dictionary imports replace a single progress line with a title and a version.
            val importing = root.resources.getString(R.string.annotation_importing)
            val installedTitle = root.resources.getString(R.string.annotation_installed)
            val version = "SudachiDict Core 20261015"
            val task = state.show(importing, MessageKind.Progress)
            settle()
            val progressBounds = singleCard().boundsInRoot
            val titleInset = textBounds(importing).left - progressBounds.left
            checkContrast(root, progressBounds, theme)
            val success = TopMessage(installedTitle, MessageKind.Success, detail = version)
            assertTrue(task.update(success))
            settle {
                assertEquals(listOf(installedTitle, version), texts())
                val bounds = singleCard().boundsInRoot
                assertEquals(progressBounds.top, bounds.top, 1f)
                assertEquals(titleInset, textBounds(installedTitle).left - bounds.left, 1f)
                assertTrue(bounds.height > progressBounds.height)
                checkContrast(root, bounds, theme)
            }
            assertSame(task, state.visible.single())
            shadowOf(Looper.getMainLooper()).idleFor(requireNotNull(success.durationMillis), TimeUnit.MILLISECONDS)
            settle()
            assertTrue(state.visible.isEmpty())

            val progress = TopMessage("Installing", MessageKind.Progress)
            var dismissed = 0
            val handle = state.show(progress) { dismissed++ }
            settle()
            assertTrue("Installing" in texts())
            val card = singleCard()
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
            val installed = singleCard()
            checkContrast(root, installed.boundsInRoot, theme)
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
            val persistent = singleCard()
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
            assertEquals(listOf(next, error), state.visible)
            touchButton(1)
            settle()
            assertSame(next, state.visible.single())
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
            assertEquals(listOf("Last", "Middle", "First"), texts())
            val positions = rows()
            assertEquals(3, positions.size)
            assertTrue(positions.zipWithNext().all { (a, b) -> a.bottom < b.top })
            assertTrue(positions.all { kotlin.math.abs(it.center.x - 180f) <= 1f })
            shadowOf(Looper.getMainLooper()).idleFor(1600, TimeUnit.MILLISECONDS)
            middle.dismiss()
            settle()
            assertEquals(listOf(waiting, last, first), state.visible)
            assertEquals(listOf("Waiting", "Last", "First"), texts())
            assertEquals(positions[1].top, rows()[1].top, 1f)
            shadowOf(Looper.getMainLooper()).idleFor(1500, TimeUnit.MILLISECONDS)
            settle()
            assertEquals(listOf(last, first), state.visible)
            first.dismiss()
            last.dismiss()
            settle()

            val longText = "Long message\n".repeat(60)
            val long = state.show(TopMessage(longText, durationMillis = null))
            settle()
            fun scrollNode() = nodes().single { it.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) != null }
            fun scrollOffset() = scrollNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
            assertTrue(scrollNode().config[SemanticsActions.ScrollBy].action!!.invoke(0f, 180f))
            settle()
            assertTrue(scrollOffset() > 100f)
            long.update(TopMessage(longText, detail = "Updated", durationMillis = null))
            settle()
            assertTrue("An update must preserve the current scroll position", scrollOffset() > 100f)
            val notice = state.show("New notice")
            settle()
            assertEquals("A new timed message must be visible above older messages", 0f, scrollOffset(), 1f)
            notice.dismiss()
            long.dismiss()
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
            assertEquals(listOf("D", "C", "B", pending), texts())
            assertEquals(0, closed)
            touchText(pending)
            settle()
            assertEquals(listOf("D", "C", "B", collapse, "A"), texts())
            val copy = root.resources.getString(android.R.string.copy)
            touch(nodes().single {
                it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(copy) == true
            }.boundsInRoot.center)
            settle()
            assertEquals(detail, clipboard.primaryClip?.getItemAt(0)?.text?.toString())
            touchText(collapse)
            settle()
            assertEquals(listOf("D", "C", "B", pending), texts())
            assertEquals(0, closed)
            shadowOf(Looper.getMainLooper()).idleFor(3700, TimeUnit.MILLISECONDS)
            settle()
            assertTrue(d !in state.visible)
            assertEquals(listOf(c, b, a), state.visible)
            assertEquals(listOf("C", "B", "A"), texts())
            assertTrue(rows().zipWithNext().all { (upper, lower) -> upper.bottom < lower.top })
            val more = state.show(TopMessage("E", durationMillis = null))
            settle()
            touchText(pending)
            settle()
            val newest = state.show(TopMessage("F", durationMillis = null))
            settle()
            assertEquals(listOf("F", "E", "C", collapse, "B", "A"), texts())
            newest.dismiss()
            settle()
            assertEquals(listOf("E", "C", "B", collapse, "A"), texts())
            val close = root.resources.getString(R.string.action_close)
            touch(nodes().filter {
                it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(close) == true
            }.maxBy { it.boundsInRoot.top }.boundsInRoot.center)
            settle()
            assertEquals(1, closed)
            assertEquals(listOf(more, c, b), state.visible)
            assertEquals(listOf("E", "C", "B"), texts())
            assertTrue(state.folded.isEmpty())
        } finally {
            root.disposeComposition()
            recomposer.cancel()
            scope.cancel()
            controller.pause().stop().destroy()
        }
    }
}
