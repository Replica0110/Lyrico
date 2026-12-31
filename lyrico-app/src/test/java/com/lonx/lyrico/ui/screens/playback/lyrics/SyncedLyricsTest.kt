package com.lonx.lyrico.ui.screens.playback.lyrics

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.os.SystemClock
import android.view.MotionEvent
import android.view.ViewGroup
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    private var position by mutableLongStateOf(0L)
    private var dragging by mutableStateOf(false)
    private var fontSize by mutableStateOf(22.sp)
    private var showRuby by mutableStateOf(true)
    private var showRomanization by mutableStateOf(true)

    @Test
    fun sweepWrapsThenFadesJustBeforeTheNextLineAndFollowsSeek() {
        val firstLine = "[00:01.00]<00:01.00>${"Wide text ".repeat(8)}<00:05.00>"
        withLyrics("$firstLine\n${rows()}", 1_400L) { timeline ->
            val nextStartMs = timeline.lines[1].startMs
            val fadeStartMs = nextStartMs - LYRIC_FADE_LEAD_MS
            val first = redBounds()
            assertFalse(first.isEmpty)
            moveTo(4_700L, 4)
            assertTrue(redBounds().bottom > first.bottom)
            moveTo(5_000L)
            val finished = redBounds()
            assertFalse(finished.isEmpty)
            moveTo(fadeStartMs - 1)
            assertEquals(finished, redBounds())
            moveTo(fadeStartMs, 2)
            assertFalse(redBounds().isEmpty)
            moveTo(nextStartMs - 1)
            assertTrue(redBounds().isEmpty)
            moveTo(nextStartMs)
            assertFalse(redBounds("Row 10").isEmpty)
            moveTo(45_200L)
            click("Row 45")
            assertEquals(45_000L, position)
        }
    }

    @Test
    fun seekingIntoAGapHoldsAndFadesTheOriginalAndAllStartedDetailsTogether() {
        val lyrics = """
            [00:01.00]<00:01.00>清清<00:02.00>小溪<00:03.00>
            [00:01.00]<00:01.00>qing qing<00:02.00>xiao xi<00:02.70>
            [00:01.00]A clear stream
            [00:01.00]<00:01.00>Un ruisseau <00:02.00>clair<00:04.00>
            [00:08.00]Next
        """
        withLyrics(lyrics, 500L, UiEngine.MIUIX) { timeline ->
            val nextStartMs = timeline.lines[1].startMs
            val fadeStartMs = nextStartMs - LYRIC_FADE_LEAD_MS
            val first = listOf("清清小溪", "qing qing xiao xi", "A clear stream", "Un ruisseau clair")
            assertTrue(redBounds().isEmpty)
            moveTo(4_000L)
            val finished = first.associateWith { redBounds(it) }
            for ((label, bounds) in finished) assertFalse(label, bounds.isEmpty)
            moveTo(fadeStartMs - 1)
            for ((label, bounds) in finished) assertEquals(label, bounds, redBounds(label))
            val nextTop = top("Next")
            moveTo(fadeStartMs)
            assertTrue(redBounds().isEmpty)
            assertEquals(nextTop, top("Next"), 0.1f)
            moveTo(nextStartMs)
            for (label in first) assertTrue(label, redBounds(label).isEmpty)
            assertFalse(redBounds("Next").isEmpty)
            moveTo(6_000L)
            for ((label, bounds) in finished) assertEquals(label, bounds, redBounds(label))
            assertTrue(redBounds("Next").isEmpty)
            moveTo(13_000L)
            assertFalse(redBounds("Next").isEmpty)
        }
    }

    @Test
    fun simultaneousLinesFadeSeparatelyButEachKeepsItsOwnReadingAndTranslation() {
        val lyrics = """
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata">
              <body><div>
                <p begin="1s" end="2.9s" ttm:agent="v1">Call<span ttm:role="x-translation" begin="1s" end="3.5s">First</span></p>
                <p begin="1s" end="2.95s" ttm:agent="v2">Reply<span ttm:role="x-roman" begin="1s" end="2s">Reading</span><span ttm:role="x-translation" begin="1s" end="2s">Second</span></p>
                <p begin="3s" end="4s">Next</p>
              </div></body>
            </tt>
        """
        withLyrics(lyrics, 2_899L) {
            val call = listOf("Call", "First")
            val reply = listOf("Reply", "Reading", "Second")
            for (label in call + reply) assertFalse(label, redBounds(label).isEmpty)
            moveTo(2_900L)
            for (label in call) assertTrue(label, redBounds(label).isEmpty)
            for (label in reply) assertFalse(label, redBounds(label).isEmpty)
            showRomanization = false
            frames()
            assertFalse(redBounds("Reply").isEmpty)
            assertFalse(redBounds("Second").isEmpty)
            assertFalse("Reading" in texts())
            showRomanization = true
            moveTo(2_949L)
            for (label in reply) assertFalse(label, redBounds(label).isEmpty)
            moveTo(2_950L)
            assertTrue(redBounds().isEmpty)
            moveTo(3_000L)
            assertFalse(redBounds("Next").isEmpty)
        }
    }

    @Test
    fun overlappingLineKeepsItsReadingAndTranslationLitUntilTheOriginalEnds() {
        val lyrics = """
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata">
              <body><div>
                <p begin="1s" end="5s" ttm:agent="v1">Call<span ttm:role="x-roman" begin="0.8s" end="3s">Reading</span><span ttm:role="x-translation" begin="1s" end="6s">Meaning</span></p>
                <p begin="4s" end="7s" ttm:agent="v2">Reply</p>
              </div></body>
            </tt>
        """
        withLyrics(lyrics, 799L, UiEngine.MIUIX) {
            val call = listOf("Call", "Reading", "Meaning")
            assertTrue(redBounds().isEmpty)
            moveTo(800L)
            assertFalse(redBounds("Reading").isEmpty)
            assertTrue(redBounds("Call").isEmpty)
            assertTrue(redBounds("Meaning").isEmpty)
            moveTo(1_000L)
            for (label in call) assertFalse(label, redBounds(label).isEmpty)
            moveTo(4_500L)
            for (label in call) assertFalse(label, redBounds(label).isEmpty)
            assertFalse(redBounds("Reply").isEmpty)
            moveTo(5_000L)
            for (label in call) assertTrue(label, redBounds(label).isEmpty)
            assertFalse(redBounds("Reply").isEmpty)
        }
    }

    @Test
    fun romanizationSweepsAtItsOwnPaceBeforeAndAfterTheMainLineEnds() {
        val lyrics = """
            [00:01.00]<00:01.00>清清<00:01.45>小溪<00:03.00>
            [00:01.00]<00:02.00>qing qing<00:03.20>xiao xi<00:04.60>
            [00:01.00]A clear stream
        """
        withLyrics(lyrics, 1_800L) {
            val reading = "qing qing xiao xi"
            assertFalse(redBounds("清清小溪").isEmpty)
            assertTrue(redBounds(reading).isEmpty)
            val meaning = redBounds("A clear stream")
            assertFalse(meaning.isEmpty)
            moveTo(2_600L)
            val early = redBounds(reading)
            assertFalse(early.isEmpty)
            moveTo(4_100L)
            assertTrue(redBounds(reading).width() > early.width() * 2)
            assertFalse(redBounds("清清小溪").isEmpty)
            assertEquals(meaning, redBounds("A clear stream"))
            moveTo(2_600L, 3)
            assertEquals(early, redBounds(reading))
            moveTo(4_600L)
            val finished = redBounds(reading)
            assertTrue(finished.width() > early.width() * 2)
            moveTo(60_000L)
            assertEquals(finished, redBounds(reading))
            assertFalse(redBounds("清清小溪").isEmpty)
            assertEquals(meaning, redBounds("A clear stream"))
            moveTo(2_600L, 3)
            assertEquals(early, redBounds(reading))
            moveTo(1_800L)
            assertTrue(redBounds(reading).isEmpty)
        }
    }

    @Test
    fun wholeLineTtmlDetailsLightUpAtTheirOwnStartsAndStayLitThroughTheOutro() {
        val lyrics = """
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata">
              <head><metadata>
                <translation><text for="a" begin="2s" end="3s">Translation</text></translation>
                <translation><text for="a" begin="1s" end="4s">Same interval</text></translation>
              </metadata></head>
              <body><div><p key="a" begin="1s" end="4s">Original<span ttm:role="x-roman" begin="3s" end="5s">Reading</span></p></div></body>
            </tt>
        """
        withLyrics(lyrics, 999L, UiEngine.MIUIX) { timeline ->
            assertTrue(timeline.lines.single().details.all { it.words.isEmpty() })
            assertTrue(redBounds().isEmpty)
            moveTo(1_000L)
            assertFalse(redBounds("Original").isEmpty)
            assertFalse(redBounds("Same interval").isEmpty)
            assertTrue(redBounds("Translation").isEmpty)
            assertTrue(redBounds("Reading").isEmpty)
            moveTo(2_000L)
            assertFalse(redBounds("Translation").isEmpty)
            assertTrue(redBounds("Reading").isEmpty)
            for (time in listOf(3_000L, 30_000L)) {
                moveTo(time)
                for (label in listOf("Original", "Translation", "Same interval", "Reading")) {
                    assertFalse("$label at $time", redBounds(label).isEmpty)
                }
            }
        }
    }

    @Test
    fun nestedTtmlWordsFinishAtTheRoleBoundaryAndStayLit() {
        val lyrics = """
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata">
              <body><div><p begin="1s" end="6s">Original<span ttm:role="x-translation" begin="2s" end="4s">
                <span begin="2s">First </span><span begin="3s">second</span>
              </span></p></div></body>
            </tt>
        """
        withLyrics(lyrics, 3_500L) { timeline ->
            val detail = timeline.lines.single().details.single()
            assertEquals(listOf(3_000L, 4_000L), detail.words.map { it.endMs })
            assertFalse(redBounds(detail.text).isEmpty)
            moveTo(4_000L)
            val finished = redBounds(detail.text)
            assertFalse(finished.isEmpty)
            moveTo(5_000L)
            assertEquals(finished, redBounds(detail.text))
            assertFalse(redBounds("Original").isEmpty)
        }
    }

    @Test
    fun twoLineVerbatimLrcAlsoSweepsTheSecondLine() {
        val lyrics = """
            [00:01.00]清清[00:01.40]小溪[00:05.00]
            [00:01.00]qing qing [00:04.00]xiao xi[00:05.00]
        """
        withLyrics(lyrics, 2_300L) {
            val reading = "qing qing xiao xi"
            val early = redBounds(reading)
            assertFalse(early.isEmpty)
            moveTo(4_800L, 3)
            val late = redBounds(reading)
            assertTrue("$early -> $late", late.width() > early.width() * 2)
        }
    }

    @Test
    fun everyTimedLineSweepsEvenBelowUntimedLinesWithTheSameTimestamp() {
        val lyrics = """
            [00:01.00]清清小溪
            [00:01.00]qing qing xiao xi
            [00:01.00]<00:01.00>A clear <00:02.00>stream<00:05.00>
            [00:01.00]<00:01.00>Un ruisseau <00:04.00>clair<00:05.00>
        """
        withLyrics(lyrics, 2_200L) {
            val main = redBounds("清清小溪")
            val untimed = redBounds("qing qing xiao xi")
            val english = redBounds("A clear stream")
            val french = redBounds("Un ruisseau clair")
            assertFalse(english.isEmpty || french.isEmpty)
            moveTo(4_900L, 3)
            assertEquals(main, redBounds("清清小溪"))
            assertEquals(untimed, redBounds("qing qing xiao xi"))
            assertTrue(redBounds("A clear stream").width() > english.width())
            assertTrue(redBounds("Un ruisseau clair").width() > french.width() * 2)
        }
    }

    @Test
    fun rtlWordRevealsFromRightToLeft() {
        withLyrics("[00:01.00]<00:01.00>שלוםשלוםשלום<00:05.00>", 2_000L) {
            val early = redBounds()
            assertFalse(early.isEmpty)
            moveTo(4_500L, 4)
            val late = redBounds()
            assertTrue(late.left < early.left)
            assertEquals(early.right.toFloat(), late.right.toFloat(), 2f)
        }
    }

    @Test
    fun staticRubyAddsSpaceAboveTheBaseAndTracksTheFontSizeWithoutEnablingSeek() {
        val lyrics = """
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:tts="http://www.w3.org/ns/ttml#styling">
              <body><div><p><span tts:ruby="container"><span tts:ruby="base">A</span><span tts:ruby="text">abc</span></span></p></div></body>
            </tt>
        """
        withLyrics(lyrics, 0L) {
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
        val lyrics = """
            [00:01.00]v2:<00:01.00>Reply<00:04.00>
            [00:01.00]v1:<00:01.00>Call<00:03.00>
            [00:01.00]v2:Answer
            [00:01.00]v1:Hello
            [00:04.00]v1000:<00:04.00>Both<00:06.00>
        """
        withLyrics(lyrics, 2_200L) {
            fun activeParts() = nodes().count { it.config.getOrNull(SemanticsProperties.Selected) == true }
            fun x(text: String) = findLabel(text).boundsInRoot.center.x
            assertTrue(texts().toString(), texts().none { it.startsWith("v1:") || it.startsWith("v2:") })
            assertEquals(2, activeParts())
            assertTrue(x("Call") < 120f && x("Hello") < 120f)
            assertTrue(x("Reply") > 240f && x("Answer") > 240f)
            assertEquals(180f, x("Both"), 2f)
            moveTo(3_500L)
            assertEquals(2, activeParts())
            assertFalse(redBounds("Call").isEmpty)
            assertFalse(redBounds("Hello").isEmpty)
            moveTo(3_999L)
            assertTrue(redBounds("Call").isEmpty)
            assertTrue(redBounds("Hello").isEmpty)
            assertFalse(redBounds("Reply").isEmpty)
            moveTo(4_500L)
            assertEquals(1, activeParts())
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
                val text = findLabel("Line $index")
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
        withLyrics(rows(35), 10_050L) {
            val focus = top("Row 10")
            val next = top("Row 11")
            val later = top("Row 14")
            moveTo(11_050L, 6)
            val distance = next - top("Row 11")
            assertTrue(distance > 0f && distance < next - focus)
            assertTrue(distance > later - top("Row 14"))
            frames()
            assertEquals(focus, top("Row 11"), 1f)
        }
    }

    @Test
    fun draggingInterpolatesWithinOneRowAndReversesWithoutWaitingForTheOldRequest() {
        dragging = true
        withLyrics(rows(35), 20_000L) {
            val focus = top("Row 20")
            val height = top("Row 21") - focus
            var previous = focus
            for (step in 1..8) {
                moveTo(20_000L + 80L * step, 1)
                val current = top("Row 20")
                assertTrue(current <= previous && previous - current < height / 3f)
                previous = current
            }
            assertTrue(focus - previous > height * 0.25f)
            moveTo(20_250L, 12)
            assertEquals(focus - height * 0.25f, top("Row 20"), 2f)
            moveTo(20_750L, 12)
            assertEquals(focus - height * 0.75f, top("Row 20"), 2f)
            moveTo(21_700L, 3)
            val beforeReverse = top("Row 21")
            moveTo(20_400L, 3)
            assertTrue(top("Row 21") > beforeReverse)
            dragging = false
            frames()
            assertEquals(focus, top("Row 20"), 1f)
        }
    }

    @Test
    fun releasingScrubAtTheSameTimeKeepsGlyphsAtTheSameHeight() {
        dragging = true
        fontSize = 32.sp
        withLyrics("[00:01.00]<00:01.00>MMMMMM<00:08.00>", 6_500L) {
            val during = redBounds()
            assertFalse(during.isEmpty)
            dragging = false
            frames(3)
            assertEquals(during, redBounds())
        }
    }

    @Test
    fun longScrubSkipsIntermediateScreensThenEasesTheLastStretchInEitherDirection() {
        dragging = true
        withLyrics(rows(), 10_000L) {
            val focus = top("Row 10")
            for (second in listOf(45, 51, 49)) {
                moveTo(second * 1_000L, 1)
                assertFalse("Row 32" in texts())
            }
            frames(2)
            assertTrue(top("Row 49") > focus)
            dragging = false
            frames()
            assertEquals(focus, top("Row 49"), 1f)
            moveTo(12_000L, 3)
            assertTrue(top("Row 12") < focus)
            frames()
            assertEquals(focus, top("Row 12"), 1f)
        }
    }

    @Test
    fun fingerCanInterruptFollowingUntilAPositionIsChosen() {
        withLyrics(rows(), 10_000L) {
            val focus = top("Row 10")
            moveTo(11_000L, 4)
            browseForward()
            moveTo(45_000L, 10)
            assertFalse("Row 45" in texts())
            click("Row 17")
            frames()
            assertEquals(17_000L, position)
            assertEquals(focus, top("Row 17"), 1f)
        }
    }

    @Test
    fun followRequestReturnsToThePausedLineWithoutSeeking() {
        val timeline = LyricsPreviewTimeline.parse(rows())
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
        val lyrics = "[00:01.00]<00:01.00>${"Wide text ".repeat(24)}<00:09.00>"
        fontSize = 32.sp
        withLyrics(lyrics, 1_100L, modifier = Modifier.height(160.dp)) {
            fun scroll() = nodes().firstNotNullOf { it.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) }.value()
            val start = scroll()
            moveTo(6_000L)
            assertTrue(scroll() > start)
            assertFalse(redBounds().isEmpty)
            moveTo(1_100L)
            assertEquals(start, scroll(), 0.001f)
        }
    }

    private fun rows(last: Int = 55) = (10..last).joinToString("\n") { "[00:$it.00]Row $it" }

    private fun withLyrics(
        lyrics: String,
        startMs: Long,
        engine: UiEngine = UiEngine.SALT,
        modifier: Modifier = Modifier,
        test: DialogTestHost.(LyricsPreviewTimeline) -> Unit,
    ) {
        val timeline = LyricsPreviewTimeline.parse(lyrics.trimIndent())
        position = startMs
        withDialogs(engine, content = {
            SyncedLyrics(
                timeline = timeline,
                positionMs = { position },
                isPlaying = true,
                isScrubbing = dragging,
                onSeek = { position = it },
                showRomanization = showRomanization,
                showTranslation = true,
                textStyle = TextStyle(fontSize = fontSize),
                secondaryStyle = TextStyle.Default,
                textColor = if (timeline.hasTiming) Color.Black else Color.Red,
                activeColor = Color.Red,
                showRuby = showRuby,
                modifier = modifier,
            )
        }) { test(timeline) }
    }

    private fun DialogTestHost.moveTo(timeMs: Long, frameCount: Int? = null) {
        position = timeMs
        if (frameCount == null) frames() else frames(frameCount)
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

    private fun DialogTestHost.top(label: String) = findLabel(label).boundsInRoot.top

    private fun DialogTestHost.redBounds(label: String? = null): Rect {
        val area = label?.let { findLabel(it).boundsInRoot }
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
