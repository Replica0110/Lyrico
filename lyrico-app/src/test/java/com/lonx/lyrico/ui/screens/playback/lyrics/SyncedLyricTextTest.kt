package com.lonx.lyrico.ui.screens.playback.lyrics

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.ViewGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.domain.lyrics.LyricsPreviewLine
import com.lonx.lyrico.domain.lyrics.LyricsPreviewRuby
import com.lonx.lyrico.domain.lyrics.LyricsPreviewTimeline
import com.lonx.lyrico.domain.lyrics.LyricsPreviewWord
import com.lonx.lyrico.ui.components.dialog.withDialogs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.math.roundToInt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SyncedLyricTextTest {
    private val style = TextStyle(fontSize = 32.sp, lineHeight = 42.sp)

    @Test
    @Config(sdk = [28, 35])
    fun oneTimedPairLiftsEachGlyphAndItsOwnReadingSeparately() {
        val line = LyricsPreviewLine(
            1000, 3000, "田田", listOf(LyricsPreviewWord(1000, 3000, 0, 2)),
            ruby = listOf("tin4", "tin4").mapIndexed { i, text -> LyricsPreviewRuby(i, i + 1, text, 1000, 3000) },
        )
        var position by mutableLongStateOf(1000L)
        val emphasis = mutableStateOf(1f)
        lateinit var sweep: LyricSweep
        withDialogs(UiEngine.SALT, content = {
            val measurer = rememberTextMeasurer()
            val reading = LyricReadings(
                line.ruby, line.words.isNotEmpty(), measurer, LocalDensity.current, style, style.fontSize,
            )
            sweep = LyricSweep(measurer.measure(line.text, reading.bodyStyle), line.words, 32f)
            Box(Modifier.padding(12.dp)) {
                SyncedLyricText(
                    line.text, line.words, { position }, emphasis, style,
                    textColor = Color.Blue, activeColor = Color.Red, active = position in line.startMs until line.endMs,
                    ruby = line.ruby, liftWords = true,
                )
            }
        }) {
            val root = activity.requireViewById<ViewGroup>(android.R.id.content).getChildAt(0)
            val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
            fun frame(time: Long): List<Float> {
                position = time
                frames(3)
                bitmap.eraseColor(0)
                root.draw(Canvas(bitmap))
                return sweep.glyphs.flatMap { glyph ->
                    val left = 12 + glyph.bounds.left.roundToInt()
                    val right = 12 + glyph.bounds.right.roundToInt()
                    // 注音和正文分别取笔画重心，验证实际绘制而非只验证时间函数。
                    listOf(9..33, 34..78).map { rows ->
                        var weight = 0f
                        var center = 0f
                        for (x in left until right) for (y in rows) {
                            val pixel = bitmap.getPixel(x, y)
                            val alpha = android.graphics.Color.alpha(pixel)
                            center += y * alpha
                            weight += alpha
                        }
                        check(weight > 0f) { "No ink in $left..$right $rows" }
                        center / weight
                    }
                }
            }
            try {
                val initial = frame(1000)
                // 以 32ms 步长实测笔画重心。逐像素取整会出现接近 1px 的单帧跳变。
                val samples = (1300L..1780L step 32).map { frame(it) }
                for (i in 0..1) {
                    val centers = samples.map { it[i] }
                    assertTrue(centers.toString(), centers.first() - centers.last() > 0.8f)
                    assertTrue(centers.toString(), centers.zipWithNext().all { (a, b) -> a - b in 0.02f..0.3f })
                }
                val middle = frame(2000)
                // 组内过渡到两字交界时，柔边必须同时覆盖两边的笔画。
                for (glyph in sweep.glyphs) {
                    val left = 12 + glyph.bounds.left.roundToInt()
                    val right = 12 + glyph.bounds.right.roundToInt()
                    assertTrue((left until right).any { x ->
                        (34..78).any { y ->
                            val pixel = bitmap.getPixel(x, y)
                            android.graphics.Color.red(pixel) > 20 && android.graphics.Color.blue(pixel) > 20
                        }
                    })
                }
                val end = frame(2990)
                assertEquals(4, middle.size)
                for (i in 0..1) {
                    assertTrue("$initial -> $middle", initial[i] - middle[i] > 1.2f)
                    assertTrue("$initial -> $middle", initial[i + 2] - middle[i + 2] < 0.9f)
                    assertTrue("$middle -> $end", middle[i + 2] - end[i + 2] > 1.2f)
                    assertTrue("$middle -> $end", abs(middle[i] - end[i]) < 0.9f)
                }
                assertEquals(middle, frame(2000))
                // 跳转后第一帧仍应保留上一句最后画面，再随行强调淡出。
                val retained = bitmap.copy(Bitmap.Config.ARGB_8888, false)
                frame(8000)
                assertTrue(bitmap.sameAs(retained))
                retained.recycle()
                emphasis.value = 0f
                assertEquals(initial[1], frame(8000)[1], 0.5f)
            } finally {
                bitmap.recycle()
            }
        }
    }

    @Test
    fun readingFontAndWeightFollowTheBaseText() {
        val rubies = listOf(LyricsPreviewRuby(0, 1, "tsuyo", null, null))
        withDialogs(UiEngine.MIUIX, content = {
            val measurer = rememberTextMeasurer()
            for (weight in listOf(FontWeight.Normal, FontWeight.Bold)) {
                val reading = LyricReadings(
                    rubies, false, measurer, LocalDensity.current,
                    style.copy(fontFamily = FontFamily.Monospace, fontWeight = weight), style.fontSize,
                )
                val layout = measurer.measure("強", reading.bodyStyle)
                val glyphs = LyricSweep(layout, emptyList(), 32f).glyphs
                val label = reading.captions(glyphs, layout.size.width).single()
                assertEquals(weight, label.layout.layoutInput.style.fontWeight)
                assertEquals(FontFamily.Monospace, label.layout.layoutInput.style.fontFamily)
            }
        }) {}
    }

    @Test
    fun variableLengthReadingsKeepHanSpacingAndFitEachWrappedRow() {
        withDialogs(UiEngine.SALT, content = {
            val measurer = rememberTextMeasurer()
            val density = LocalDensity.current
            fun captions(
                text: String,
                readings: List<String>,
                timedBase: Boolean,
                maxWidth: Int = Constraints.Infinity,
                lines: Int = 1,
            ): List<LyricCaption> {
                val rubies = readings.mapIndexed { i, reading -> LyricsPreviewRuby(i, i + 1, reading, null, null) }
                val reading = LyricReadings(rubies, timedBase, measurer, density, style, style.fontSize)
                val layout = measurer.measure(text, reading.bodyStyle, constraints = Constraints(maxWidth = maxWidth))
                val glyphs = LyricSweep(layout, emptyList(), 32f).glyphs
                val labels = reading.captions(glyphs, layout.size.width)
                assertEquals(text, readings.size, labels.size)
                assertEquals(text, lines, layout.lineCount)
                for (label in labels) {
                    assertEquals(text, label.base.bounds.center.x, label.bounds.center.x, 0.01f)
                    assertTrue(text, label.bounds.left >= -0.01f && label.bounds.right <= layout.size.width + 0.01f)
                    assertTrue(text, label.scaleX > 0f && label.scaleX <= 1f)
                }
                for ((a, b) in labels.zipWithNext()) {
                    if (a.bounds.top != b.bounds.top) continue
                    assertTrue(text, a.bounds.right <= b.bounds.left + 0.01f)
                    assertTrue(text, b.origin.x - (a.origin.x + a.layout.size.width * a.scaleX) >= 3f)
                }
                return labels
            }

            val tones = captions(
                "田田田田田田", listOf("aa1", "soeng6", "go2", "gwong1", "jyut6", "a3"), timedBase = false,
            )
            assertEquals(0.58f, tones.first().layout.layoutInput.style.fontSize.value / style.fontSize.value, 0.001f)
            val advances = tones.zipWithNext { a, b -> b.bounds.center.x - a.bounds.center.x }
            assertTrue(advances.toString(), advances.max() - advances.min() < 2f)

            val wrapped = captions(
                "い強い強強強", listOf("i", "tsuyo", "i", "tsuyo", "tsuyo", "tsuyo"),
                timedBase = true, maxWidth = 100, lines = 2,
            )
            assertTrue(wrapped[1].scaleX > wrapped[4].scaleX)
            assertTrue(wrapped[1].bounds.width > wrapped[1].base.bounds.width)
        }) {}
    }

    @Test
    @Config(sdk = [28, 35])
    fun kanaAndKanjiKeepTheirPositionsAndLineBreaksWithPartialOrLongReadings() {
        val text = "青空に強い風が吹く"
        val annotated = listOf("ni", "tsuyo", "i", "kaze", "ga", "fu", "ku").mapIndexed { index, reading ->
            LyricsPreviewRuby(index + 2, index + 3, reading, null, null)
        }
        var rubies by mutableStateOf(emptyList<LyricsPreviewRuby>())
        val focus = mutableStateOf(1f)
        withDialogs(UiEngine.MIUIX, content = {
            Box(Modifier.width(202.dp)) {
                SyncedLyricText(
                    text, emptyList(), { 0L }, focus, style.copy(letterSpacing = 0.025.em),
                    textColor = Color.Black, activeColor = Color.Black, active = false,
                    ruby = rubies, liftWords = false,
                )
            }
        }) {
            fun layout(): TextLayoutResult {
                val read = nodes().firstNotNullOf { it.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action }
                val results = mutableListOf<TextLayoutResult>()
                assertTrue(read(results))
                return results.single()
            }
            val plain = layout()
            assertTrue(plain.lineCount > 1)
            for (variant in listOf(annotated, annotated.map { it.copy(text = "a") }, emptyList())) {
                rubies = variant
                frames(3)
                val current = layout()
                for (index in text.indices) {
                    assertEquals(plain.getLineForOffset(index), current.getLineForOffset(index))
                    assertEquals("center at $index", plain.getBoundingBox(index).center.x,
                        current.getBoundingBox(index).center.x, 0.1f)
                }
                assertEquals(plain.lineCount, current.lineCount)
            }
        }
    }

    @Test
    @Config(sdk = [28, 35])
    fun wrappedEnglishWordLiftsTogetherWhileTheSweepKeepsItsSyllableTimes() {
        withDialogs(UiEngine.SALT, content = {
            val text = "我beautiful你"
            val words = listOf(
                LyricsPreviewWord(0, 300, 0, 1),
                LyricsPreviewWord(300, 600, 1, 5),
                LyricsPreviewWord(600, 800, 5, 7),
                LyricsPreviewWord(800, 1200, 7, 10),
                LyricsPreviewWord(1200, 1500, 10, 11),
            )
            val layout = rememberTextMeasurer().measure(text, style, constraints = Constraints(maxWidth = 100))
            val sweep = LyricSweep(layout, words, 32f)
            val word = sweep.glyphs.filter { it.start in 1..9 }
            assertTrue(word.first().bounds.top < word.last().bounds.top)
            for (now in listOf(300L, 600L, 800L, 1200L)) {
                val lift = sweep.liftAt(now, word.first())
                assertTrue(lift in 0.01f..0.99f)
                for (glyph in word) assertEquals(lift, sweep.liftAt(now, glyph), 0f)
            }
            assertEquals(word.first { it.start == 5 }.distance, sweep.distanceAt(600), 0.001f)
            assertEquals(word.first { it.start == 7 }.distance, sweep.distanceAt(800), 0.001f)
            assertEquals(1f, sweep.liftAt(750, sweep.glyphs.first()), 0f)
            assertEquals(0f, sweep.liftAt(750, sweep.glyphs.last()), 0f)
        }) {}
    }

    @Test
    fun neighboringWordsAndCjkGlyphsRiseInSequenceAcrossLanguages() {
        withDialogs(UiEngine.MIUIX, content = {
            val measurer = rememberTextMeasurer()
            for (units in listOf(
                listOf("I ", "don't ", "think ", "we’re ", "late"),
                listOf("天", "边", "的", "白", "云"),
                listOf("君", "の", "名", "前", "が"),
                listOf("하", "늘", "아", "래", "서"),
            )) {
                val text = units.joinToString("")
                val offsets = units.runningFold(0) { offset, unit -> offset + unit.length }
                val words = units.indices.map { i ->
                    LyricsPreviewWord(i * 300L, (i + 1) * 300L, offsets[i], offsets[i + 1])
                }
                val sweep = LyricSweep(measurer.measure(text, style), words, 32f)
                val progress = listOf(1f, 0.95f, 0.5f, 0.05f, 0f)
                for (i in units.indices) {
                    val group = sweep.glyphs.filter { it.start in offsets[i] until offsets[i + 1] }
                    for (glyph in group) assertEquals(text, progress[i], sweep.liftAt(750, glyph), 0.01f)
                }
            }
        }) {}
    }

    @Test
    fun whitespaceRespectsTimedBreaksAndSeparatesWrappedWords() {
        withDialogs(UiEngine.SALT, content = {
            val measurer = rememberTextMeasurer()
            for (separator in listOf(" ", "\u200B")) {
                val text = "go${separator}on"
                val layout = measurer.measure(text, style, constraints = Constraints(maxWidth = 55))
                assertEquals(2, layout.lineCount)
                for (split in 2..3) {
                    val words = listOf(LyricsPreviewWord(0, 400, 0, split), LyricsPreviewWord(800, 1200, split, 5))
                    val sweep = LyricSweep(layout, words, 32f)
                    assertEquals(1f, sweep.liftAt(400, sweep.glyphs.first()), 0f)
                    assertEquals(0f, sweep.liftAt(800, sweep.glyphs.last()), 0f)
                }
            }
        }) {}
    }

    @Test
    fun independentlyTimedSpacesDoNotExtendWordLifts() {
        val line = LyricsPreviewTimeline.parse(
            "[00:00.00]<00:00.00> <00:01.00>go<00:01.40> <00:02.40>on<00:02.80> <00:03.80>",
        ).lines.single()
        withDialogs(UiEngine.SALT, content = {
            val layout = rememberTextMeasurer().measure(line.text, style)
            val sweep = LyricSweep(layout, line.words, 32f)
            val go = sweep.glyphs.first { line.text[it.start] == 'g' }
            val on = sweep.glyphs.first { line.text[it.start] == 'n' }
            assertEquals(0f, sweep.liftAt(1000, go), 0f)
            assertEquals(1f, sweep.liftAt(1400, go), 0f)
            assertEquals(0f, sweep.liftAt(2400, on), 0f)
            assertEquals(1f, sweep.liftAt(2800, on), 0f)
        }) {}
    }

    @Test
    fun shortWordsStayNearTheirBeatAndRestsStopTheLift() {
        withDialogs(UiEngine.SALT, content = {
            val layout = rememberTextMeasurer().measure("I go now", style)
            val sweep = LyricSweep(layout, listOf(
                LyricsPreviewWord(0, 2000, 0, 2),
                LyricsPreviewWord(2000, 2100, 2, 5),
                LyricsPreviewWord(2400, 2700, 5, 8),
            ), 32f)
            val first = sweep.glyphs.first()
            val go = sweep.glyphs.first { it.start == 2 }
            val last = sweep.glyphs.last()
            assertEquals(0f, sweep.liftAt(1800, go), 0f)
            assertTrue(sweep.liftAt(2000, go) in 0.01f..0.5f)
            assertTrue(sweep.liftAt(2000, first) < 1f)
            assertEquals(1f, sweep.liftAt(2100, go), 0f)
            assertEquals(0f, sweep.liftAt(2400, last), 0f)
        }) {}
    }

    @Test
    fun shortSyllablesOverlapAndALongJoinedWordRisesThroughoutItsDuration() {
        withDialogs(UiEngine.SALT, content = {
            val measurer = rememberTextMeasurer()
            val words = listOf(LyricsPreviewWord(0, 220, 0, 1), LyricsPreviewWord(221, 440, 1, 2))
            val pair = LyricSweep(measurer.measure("田田", style), words, 32f)
            val first = pair.glyphs.first()
            val second = pair.glyphs.last()
            assertTrue(pair.liftAt(200, second) > 0f)
            assertTrue(pair.liftAt(200, first) > pair.liftAt(200, second))
            assertTrue(pair.liftAt(221, first) > pair.liftAt(220, first))
            val text = "سلام"
            val joined = LyricSweep(
                measurer.measure(text, style), listOf(LyricsPreviewWord(0, 2000, 0, text.length)), 32f,
            )
            val glyph = joined.glyphs.single()
            assertTrue(glyph.rtl)
            assertTrue(joined.liftAt(100, glyph) > 0f)
            assertTrue(joined.liftAt(1900, glyph) < 1f)
            assertEquals(1f, joined.liftAt(2000, glyph), 0f)
        }) {}
    }

    @Test
    fun cursorIsMonotoneAcrossWrapAndHoldsAtRestsWithoutSplittingGraphemes() {
        withDialogs(UiEngine.SALT, content = {
            val text = "𠮷éfi田田田田"
            val words = listOf(
                LyricsPreviewWord(0, 200, 0, 2),
                LyricsPreviewWord(200, 2200, 2, 6),
                LyricsPreviewWord(2400, 2600, 6, text.length),
            )
            val layout = rememberTextMeasurer().measure(text, style, constraints = Constraints(maxWidth = 90))
            val sweep = LyricSweep(layout, words, 32f)
            assertEquals(listOf("𠮷", "é", "fi"), sweep.glyphs.take(3).map { text.substring(it.start, it.end) })
            assertTrue(sweep.rowTop(2599) > sweep.rowTop(0))
            assertEquals(sweep.distanceAt(2200), sweep.distanceAt(2380), 0.001f)
            for (time in 0L until 2600L) assertTrue(sweep.distanceAt(time + 1) >= sweep.distanceAt(time) - 0.001f)
        }) {}
    }
}
