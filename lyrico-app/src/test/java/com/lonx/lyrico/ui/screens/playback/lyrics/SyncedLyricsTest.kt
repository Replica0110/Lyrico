package com.lonx.lyrico.ui.screens.playback.lyrics

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.os.SystemClock
import android.view.MotionEvent
import android.view.ViewGroup
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.descendants
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.domain.lyrics.LyricsPreviewTimeline
import com.lonx.lyrico.ui.components.dialog.DialogTestHost
import com.lonx.lyrico.ui.components.dialog.withDialogs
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
class SyncedLyricsTest {
    @Test
    fun sweepWrapsThenClearsDuringGapAndFollowsSeek() {
        val timeline = LyricsPreviewTimeline.parse(buildString {
            appendLine("[00:01.00]<00:01.00>${"Wide text ".repeat(8)}<00:05.00>")
            for (second in 10..55) appendLine("[00:$second.00]Row $second")
        })
        var position by mutableLongStateOf(1_400L)
        var sought = -1L
        withDialogs(UiEngine.SALT, content = {
            Preview(timeline, { position }, onSeek = { sought = it })
        }) {
            val first = redBounds()
            assertFalse(first.isEmpty)
            position = 4_700L
            frames(4)
            assertTrue(redBounds().bottom > first.bottom)
            position = 6_000L
            frames()
            assertTrue(redBounds().isEmpty)
            position = 45_200L
            frames()
            click("Row 45")
            assertEquals(45_000L, sought)
        }
    }

    @Test
    fun romanizationSweepsAtItsOwnPaceBeforeAndAfterTheMainLineEnds() {
        val lyrics = LyricsPreviewTimeline.parse("""
            [00:01.00]<00:01.00>清清<00:01.45>小溪<00:03.00>
            [00:01.00]<00:02.00>qing qing<00:03.20>xiao xi<00:04.60>
            [00:01.00]A clear stream
        """.trimIndent())
        var position by mutableLongStateOf(1_800L)
        withDialogs(UiEngine.SALT, content = { Preview(lyrics, { position }) }) {
            val reading = "qing qing xiao xi"
            assertFalse(redBounds("清清小溪").isEmpty)
            assertTrue(redBounds(reading).isEmpty)
            val meaning = redBounds("A clear stream")
            assertFalse(meaning.isEmpty)
            position = 2_600L
            // 音译此时才进入自己的高亮区间，等待入场动画完成后再比较扫色宽度。
            frames()
            val early = redBounds(reading)
            assertFalse(early.isEmpty)
            position = 4_100L
            frames()
            assertTrue(redBounds(reading).width() > early.width() * 2)
            assertTrue(redBounds("清清小溪").isEmpty)
            assertEquals(meaning, redBounds("A clear stream"))
            position = 2_600L
            frames(3)
            assertEquals(early, redBounds(reading))
            position = 5_000L
            frames()
            assertTrue(redBounds().isEmpty)
        }
    }

    @Test
    fun wholeLineTtmlDetailsOnlyLightUpDuringTheirOwnIntervals() {
        val timeline = LyricsPreviewTimeline.parse("""
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata">
              <head><metadata>
                <translation><text for="a" begin="2s" end="3s">Translation</text></translation>
                <translation><text for="a" begin="1s" end="4s">Same interval</text></translation>
              </metadata></head>
              <body><div><p key="a" begin="1s" end="4s">Original<span ttm:role="x-roman" begin="3s" end="5s">Reading</span></p></div></body>
            </tt>
        """.trimIndent())
        val line = timeline.lines.single()
        assertTrue(line.details.all { it.words.isEmpty() })
        var position by mutableLongStateOf(1_500L)
        withDialogs(UiEngine.MIUIX, content = { Preview(timeline, { position }) }) {
            assertFalse(redBounds("Original").isEmpty)
            assertFalse(redBounds("Same interval").isEmpty)
            assertTrue(redBounds("Translation").isEmpty)
            position = 2_000L
            frames()
            assertFalse(redBounds("Translation").isEmpty)
            assertTrue(redBounds("Reading").isEmpty)
            position = 3_000L
            frames()
            assertTrue(redBounds("Translation").isEmpty)
            assertFalse(redBounds("Reading").isEmpty)
            position = 4_500L
            frames()
            assertTrue(redBounds("Original").isEmpty)
            assertTrue(redBounds("Same interval").isEmpty)
            assertFalse(redBounds("Reading").isEmpty)
        }
    }

    @Test
    fun nestedTtmlWordsWithoutEndStopAtTheRoleBoundary() {
        val timeline = LyricsPreviewTimeline.parse("""
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata">
              <body><div><p begin="1s" end="6s">Original<span ttm:role="x-translation" begin="2s" end="4s">
                <span begin="2s">First </span><span begin="3s">second</span>
              </span></p></div></body>
            </tt>
        """.trimIndent())
        val detail = timeline.lines.single().details.single()
        assertEquals(listOf(3_000L, 4_000L), detail.words.map { it.endMs })
        var position by mutableLongStateOf(3_500L)
        withDialogs(UiEngine.SALT, content = { Preview(timeline, { position }) }) {
            assertFalse(redBounds(detail.text).isEmpty)
            position = 5_000L
            frames()
            assertTrue(redBounds(detail.text).isEmpty)
            assertFalse(redBounds("Original").isEmpty)
        }
    }

    @Test
    fun twoLineVerbatimLrcAlsoSweepsTheSecondLine() {
        val lyrics = LyricsPreviewTimeline.parse("""
            [00:01.00]清清[00:01.40]小溪[00:05.00]
            [00:01.00]qing qing [00:04.00]xiao xi[00:05.00]
        """.trimIndent())
        var position by mutableLongStateOf(2_300L)
        withDialogs(UiEngine.SALT, content = { Preview(lyrics, { position }) }) {
            val reading = "qing qing xiao xi"
            val early = redBounds(reading)
            assertFalse(early.isEmpty)
            position = 4_800L
            frames(3)
            val late = redBounds(reading)
            assertTrue("$early -> $late", late.width() > early.width() * 2)
        }
    }

    @Test
    fun everyTimedLineSweepsEvenBelowUntimedLinesWithTheSameTimestamp() {
        val lyrics = LyricsPreviewTimeline.parse("""
            [00:01.00]清清小溪
            [00:01.00]qing qing xiao xi
            [00:01.00]<00:01.00>A clear <00:02.00>stream<00:05.00>
            [00:01.00]<00:01.00>Un ruisseau <00:04.00>clair<00:05.00>
        """.trimIndent())
        var position by mutableLongStateOf(2_200L)
        withDialogs(UiEngine.SALT, content = { Preview(lyrics, { position }) }) {
            val main = redBounds("清清小溪")
            val untimed = redBounds("qing qing xiao xi")
            val english = redBounds("A clear stream")
            val french = redBounds("Un ruisseau clair")
            assertFalse(english.isEmpty || french.isEmpty)
            position = 4_900L
            frames(3)
            assertEquals(main, redBounds("清清小溪"))
            assertEquals(untimed, redBounds("qing qing xiao xi"))
            assertTrue(redBounds("A clear stream").width() > english.width())
            assertTrue(redBounds("Un ruisseau clair").width() > french.width() * 2)
        }
    }

    @Test
    fun rtlWordRevealsFromRightToLeft() {
        val timeline = LyricsPreviewTimeline.parse("[00:01.00]<00:01.00>שלוםשלוםשלום<00:05.00>")
        var position by mutableLongStateOf(2_000L)
        withDialogs(UiEngine.SALT, content = { Preview(timeline, { position }) }) {
            val early = redBounds()
            assertFalse(early.isEmpty)
            position = 4_500L
            frames(4)
            val late = redBounds()
            assertTrue(late.left < early.left)
            assertEquals(early.right.toFloat(), late.right.toFloat(), 2f)
        }
    }

    @Test
    fun staticRubyAddsSpaceAboveTheBaseAndTracksTheFontSizeWithoutEnablingSeek() {
        val timeline = LyricsPreviewTimeline.parse("""
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:tts="http://www.w3.org/ns/ttml#styling">
              <body><div><p><span tts:ruby="container"><span tts:ruby="base">A</span><span tts:ruby="text">abc</span></span></p></div></body>
            </tt>
        """.trimIndent())
        var showRuby by mutableStateOf(true)
        var fontSize by mutableStateOf(22.sp)
        withDialogs(UiEngine.SALT, content = {
            Preview(timeline, { 0L }, showRuby, TextStyle(fontSize = fontSize))
        }) {
            assertEquals(listOf("A"), texts())
            assertTrue(nodes().any { it.config.getOrNull(SemanticsProperties.StateDescription) == "abc" })
            assertFalse(nodes().any { SemanticsActions.OnClick in it.config })
            val small = redBounds()
            fontSize = 32.sp
            frames()
            val large = redBounds()
            assertTrue(large.height() > small.height())
            showRuby = false
            frames()
            assertTrue(large.height() > redBounds().height())
            assertFalse(nodes().any { SemanticsProperties.StateDescription in it.config })
        }
    }

    @Test
    fun duetShowsBothActivePartsOnOppositeSidesAndCentersTheChorus() {
        val lyrics = LyricsPreviewTimeline.parse("""
            [00:01.00]v2:<00:01.00>Reply<00:04.00>
            [00:01.00]v1:<00:01.00>Call<00:03.00>
            [00:01.00]v2:Answer
            [00:01.00]v1:Hello
            [00:04.00]v1000:<00:04.00>Both<00:06.00>
        """.trimIndent())
        var position by mutableLongStateOf(2_200L)
        withDialogs(UiEngine.SALT, content = { Preview(lyrics, { position }) }) {
            fun activeParts() = nodes().count { it.config.getOrNull(SemanticsProperties.Selected) == true }
            fun x(text: String) = nodes().first {
                it.config.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text == text
            }.boundsInRoot.center.x
            assertTrue(texts().toString(), texts().none { it.startsWith("v1:") || it.startsWith("v2:") })
            assertEquals(2, activeParts())
            assertTrue(x("Call") < 120f && x("Hello") < 120f)
            assertTrue(x("Reply") > 240f && x("Answer") > 240f)
            assertEquals(180f, x("Both"), 2f)
            position = 3_500L
            frames()
            assertEquals(1, activeParts())
            position = 4_500L
            frames()
            assertEquals(180f, x("Both"), 2f)
        }
    }

    @Test
    fun togglingRubyAndTranslationAnimatesRowHeightAndKeepsPausedLineAnchored() {
        val rows = (1..14).joinToString("") { i ->
            """<p begin="${i}s" end="${i + 1}s" ttm:agent="${if (i % 2 == 0) "v2" else "v1"}"><span tts:ruby="container"><span tts:ruby="base">Line $i</span><span tts:ruby="text">note</span></span><span ttm:role="x-translation">Meaning $i</span></p>"""
        }
        val lyrics = LyricsPreviewTimeline.parse("""
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata"
                xmlns:tts="http://www.w3.org/ns/ttml#styling"><body><div>$rows</div></body></tt>
        """.trimIndent())
        var ruby by mutableStateOf(true)
        var translation by mutableStateOf(true)
        withDialogs(UiEngine.MIUIX, content = {
            SyncedLyrics(
                lyrics, { 7_300L }, isPlaying = false, isScrubbing = false, onSeek = null,
                showRomanization = false, showTranslation = translation, showRuby = ruby,
                textStyle = TextStyle(fontSize = 22.sp), secondaryStyle = TextStyle(fontSize = 18.sp),
                textColor = Color.Black, activeColor = Color.Blue,
            )
        }) {
            fun rowY(index: Int): Float {
                val text = nodes().firstOrNull {
                    it.config.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text == "Line $index"
                } ?: error("Missing $index from ${texts()}")
                return generateSequence(text) { it.parent }
                    .first { SemanticsProperties.Selected in it.config }.boundsInRoot.top
            }
            val anchor = rowY(7)
            fun height() = rowY(8) - rowY(7)
            val full = height()
            translation = false
            frames(4)
            val shrinking = height()
            frames()
            val withoutTranslation = height()
            assertTrue("$full > $shrinking > $withoutTranslation", shrinking < full && shrinking > withoutTranslation)
            assertFalse("Meaning 7" in texts())
            ruby = false
            frames(4)
            val collapsing = height()
            frames()
            val plain = height()
            assertTrue("$withoutTranslation > $collapsing > $plain", collapsing < withoutTranslation && collapsing > plain)
            assertEquals(anchor, rowY(7), 1.5f)
            translation = true
            ruby = true
            frames()
            assertEquals(full, height(), 1f)
            assertEquals(anchor, rowY(7), 1.5f)
            assertTrue("Meaning 7" in texts())
        }
    }

    @Test
    fun followingRowsMoveAfterTheAnchorAndSettleTogether() {
        val timeline = LyricsPreviewTimeline.parse((10..35).joinToString("\n") { "[00:$it.00]Row $it" })
        var position by mutableLongStateOf(10_050L)
        withDialogs(UiEngine.SALT, content = { Preview(timeline, { position }) }) {
            val focus = top("Row 10")
            val next = top("Row 11")
            val later = top("Row 14")
            position = 11_050L
            frames(6)
            val distance = next - top("Row 11")
            assertTrue(distance > 0f && distance < next - focus)
            assertTrue(distance > later - top("Row 14"))
            frames()
            assertEquals(focus, top("Row 11"), 1f)
        }
    }

    @Test
    fun draggingInterpolatesWithinOneRowAndReversesWithoutWaitingForTheOldRequest() {
        val timeline = LyricsPreviewTimeline.parse((10..35).joinToString("\n") { "[00:$it.00]Row $it" })
        var position by mutableLongStateOf(20_000L)
        var dragging by mutableStateOf(true)
        withDialogs(UiEngine.SALT, content = { Preview(timeline, { position }, scrubbing = dragging) }) {
            val focus = top("Row 20")
            val height = top("Row 21") - focus
            var previous = focus
            for (step in 1..8) {
                position = 20_000L + 80L * step
                frames(1)
                val current = top("Row 20")
                assertTrue(current <= previous && previous - current < height / 3f)
                previous = current
            }
            assertTrue(focus - previous > height * 0.25f)
            position = 20_250L
            frames(12)
            assertEquals(focus - height * 0.25f, top("Row 20"), 2f)
            position = 20_750L
            frames(12)
            assertEquals(focus - height * 0.75f, top("Row 20"), 2f)
            position = 21_700L
            frames(3)
            val beforeReverse = top("Row 21")
            position = 20_400L
            frames(3)
            assertTrue(top("Row 21") > beforeReverse)
            dragging = false
            frames()
            assertEquals(focus, top("Row 20"), 1f)
        }
    }

    @Test
    fun releasingScrubAtTheSameTimeKeepsGlyphsAtTheSameHeight() {
        val timeline = LyricsPreviewTimeline.parse("[00:01.00]<00:01.00>MMMMMM<00:08.00>")
        var dragging by mutableStateOf(true)
        withDialogs(UiEngine.SALT, content = {
            Preview(timeline, { 6_500L }, style = TextStyle(fontSize = 32.sp), scrubbing = dragging)
        }) {
            val during = redBounds()
            assertFalse(during.isEmpty)
            dragging = false
            frames(3)
            assertEquals(during, redBounds())
        }
    }

    @Test
    fun longScrubSkipsIntermediateScreensThenEasesTheLastStretchInEitherDirection() {
        val timeline = LyricsPreviewTimeline.parse((10..55).joinToString("\n") { "[00:$it.00]Row $it" })
        var position by mutableLongStateOf(10_000L)
        var dragging by mutableStateOf(true)
        withDialogs(UiEngine.SALT, content = { Preview(timeline, { position }, scrubbing = dragging) }) {
            val focus = top("Row 10")
            for (second in listOf(45, 51, 49)) {
                position = second * 1_000L
                frames(1)
                assertFalse("Row 32" in texts())
            }
            frames(2)
            assertTrue(top("Row 49") > focus)
            dragging = false
            frames()
            assertEquals(focus, top("Row 49"), 1f)
            position = 12_000L
            frames(3)
            assertTrue(top("Row 12") < focus)
            frames()
            assertEquals(focus, top("Row 12"), 1f)
        }
    }

    @Test
    fun fingerCanInterruptFollowingUntilAPositionIsChosen() {
        val timeline = LyricsPreviewTimeline.parse((10..55).joinToString("\n") { "[00:$it.00]Row $it" })
        var position by mutableLongStateOf(10_000L)
        withDialogs(UiEngine.SALT, content = { Preview(timeline, { position }, onSeek = { position = it }) }) {
            val focus = top("Row 10")
            position = 11_000L
            frames(4)
            browseForward()
            position = 45_000L
            frames(10)
            assertFalse("Row 45" in texts())
            click("Row 17")
            frames()
            assertEquals(17_000L, position)
            assertEquals(focus, top("Row 17"), 1f)
        }
    }

    @Test
    fun followRequestReturnsToThePausedLineWithoutSeeking() {
        val timeline = LyricsPreviewTimeline.parse((10..55).joinToString("\n") { "[00:$it.00]Row $it" })
        var request by mutableIntStateOf(0)
        withDialogs(UiEngine.SALT, content = {
            SyncedLyrics(
                timeline, { 24_350L }, isPlaying = false, isScrubbing = false,
                onSeek = { error("Unexpected seek to $it") }, followRequest = request,
                showRomanization = false, showTranslation = false,
                textStyle = TextStyle(fontSize = 22.sp), secondaryStyle = TextStyle.Default,
                textColor = Color.Black, activeColor = Color.Red,
            )
        }) {
            val focus = top("Row 24")
            val later = top("Row 30")
            repeat(2) {
                browseForward()
                frames()
                assertTrue(top("Row 30") < later - 100f)
                request++
                frames(60)
                assertEquals(focus, top("Row 24"), 1f)
            }
        }
    }

    @Test
    fun oversizedWordTracksItsWrappedLineAndCanRewindInAShortViewport() {
        val timeline = LyricsPreviewTimeline.parse("[00:01.00]<00:01.00>${"Wide text ".repeat(24)}<00:09.00>")
        var position by mutableLongStateOf(1_100L)
        withDialogs(UiEngine.SALT, content = {
            Preview(timeline, { position }, style = TextStyle(fontSize = 32.sp), modifier = Modifier.height(160.dp))
        }) {
            fun scroll() = nodes().firstNotNullOf { it.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) }.value()
            val start = scroll()
            position = 6_000L
            frames()
            assertTrue(scroll() > start)
            assertFalse(redBounds().isEmpty)
            position = 1_100L
            frames()
            assertEquals(start, scroll(), 0.001f)
        }
    }

    @Composable
    private fun Preview(
        timeline: LyricsPreviewTimeline,
        position: () -> Long,
        showRuby: Boolean = true,
        style: TextStyle = TextStyle(fontSize = 22.sp),
        modifier: Modifier = Modifier,
        scrubbing: Boolean = false,
        onSeek: (Long) -> Unit = {},
    ) {
        SyncedLyrics(
            timeline = timeline,
            positionMs = position,
            isPlaying = true,
            isScrubbing = scrubbing,
            onSeek = onSeek,
            showRomanization = true,
            showTranslation = true,
            textStyle = style,
            secondaryStyle = TextStyle.Default,
            textColor = if (timeline.hasTiming) Color.Black else Color.Red,
            activeColor = Color.Red,
            showRuby = showRuby,
            modifier = modifier,
        )
    }

    private fun DialogTestHost.browseForward() {
        val root = activity.requireViewById<ViewGroup>(android.R.id.content).getChildAt(0)
        val down = SystemClock.uptimeMillis()
        fun touch(action: Int, y: Float) {
            val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, 140f, y, 0)
            try {
                root.dispatchTouchEvent(event)
            } finally {
                event.recycle()
            }
            frames(2)
        }
        touch(MotionEvent.ACTION_DOWN, 550f)
        touch(MotionEvent.ACTION_MOVE, 440f)
        touch(MotionEvent.ACTION_MOVE, 310f)
        frames(10)
        touch(MotionEvent.ACTION_UP, 310f)
    }

    private fun DialogTestHost.nodes() = activity.requireViewById<ViewGroup>(android.R.id.content)
        .descendants.filterIsInstance<ViewRootForTest>().single()
        .semanticsOwner.getAllSemanticsNodes(mergingEnabled = false)

    private fun DialogTestHost.top(label: String) = nodes().first {
        it.config.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text == label
    }.boundsInRoot.top

    private fun DialogTestHost.redBounds(label: String? = null): Rect {
        val area = label?.let {
            nodes().firstOrNull { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text == label
            }?.boundsInRoot ?: error("Missing $label from ${texts()}")
        }
        val root = activity.requireViewById<ViewGroup>(android.R.id.content).getChildAt(0)
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(bitmap.width * bitmap.height)
        val bounds = Rect()
        try {
            root.draw(Canvas(bitmap))
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            for ((i, pixel) in pixels.withIndex()) {
                if (android.graphics.Color.red(pixel) < 200 || android.graphics.Color.green(pixel) > 40 ||
                    android.graphics.Color.alpha(pixel) < 150) continue
                val x = i % bitmap.width
                val y = i / bitmap.width
                if (area != null && (y < area.top || y >= area.bottom)) continue
                bounds.union(x, y, x + 1, y + 1)
            }
        } finally {
            bitmap.recycle()
        }
        return bounds
    }
}
