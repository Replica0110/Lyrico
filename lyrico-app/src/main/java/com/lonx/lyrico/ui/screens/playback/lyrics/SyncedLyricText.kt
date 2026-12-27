package com.lonx.lyrico.ui.screens.playback.lyrics

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.domain.lyrics.LyricsPreviewRuby
import com.lonx.lyrico.domain.lyrics.LyricsPreviewWord
import kotlin.math.roundToInt

@Composable
internal fun SyncedLyricText(
    text: String,
    words: List<LyricsPreviewWord>,
    positionMs: () -> Long,
    emphasis: State<Float>,
    style: TextStyle,
    textColor: Color,
    activeColor: Color,
    active: Boolean,
    ruby: List<LyricsPreviewRuby> = emptyList(),
    liftWords: Boolean,
    viewportHeight: Int = Int.MAX_VALUE,
    onWrappedLine: ((Int) -> Unit)? = null,
) {
    if (ruby.isEmpty() && words.isEmpty()) {
        BasicText(text, style = style, color = { lyricColor(textColor, activeColor, emphasis.value.coerceIn(0f, 1f)) })
        return
    }
    val density = LocalDensity.current
    val font = if (style.fontSize.isSpecified) style.fontSize else 18.sp
    val em = with(density) { font.toPx() }
    val measurer = if (ruby.isEmpty()) null else rememberTextMeasurer()
    val readings = remember(ruby, words.isNotEmpty(), measurer, style, density) {
        measurer?.let { LyricReadings(ruby, words.isNotEmpty(), it, density, style, font) }
    }
    val body = remember(text) { AnnotatedString(text) }
    val description = remember(ruby) { ruby.joinToString(" ") { it.text } }
    var layout by remember(body) { mutableStateOf<TextLayoutResult?>(null) }
    val prepared by remember(words, body, readings, em) {
        derivedStateOf { layout?.let { LyricDrawing(it, words, readings, em) } }
    }
    val clock by rememberUpdatedState(positionMs)
    // 超长句只在越过实际换行处时通知列表。排版、扫色与滚动共用同一条轨道。
    if (onWrappedLine != null && words.isNotEmpty()) {
        val drawing = prepared
        if (drawing != null && drawing.layout.lineCount > 1 && drawing.layout.size.height > viewportHeight) {
            LaunchedEffect(drawing, onWrappedLine) {
                snapshotFlow { drawing.sweep.rowTop(clock()).roundToInt().coerceAtLeast(0) }.collect(onWrappedLine)
            }
        }
    }
    BasicText(
        text = body,
        style = (readings?.bodyStyle ?: style).copy(color = textColor),
        onTextLayout = { layout = it },
        modifier = Modifier.semantics { if (description.isNotEmpty()) stateDescription = description }
            .drawWithCache {
                val drawing = prepared ?: return@drawWithCache onDrawWithContent { drawContent() }
                val rise = if (liftWords && words.isNotEmpty()) minOf(em * 0.1f, 3.dp.toPx()) else 0f
                if (active && drawing.timed) drawing.prepareInk(this)
                onDrawWithContent {
                    val strength = emphasis.value.coerceIn(0f, 1f)
                    val focus = lyricColor(textColor, activeColor, strength)
                    if (drawing.timed && (active || strength > 0f)) {
                        drawing.draw(this, if (active) clock() else Long.MIN_VALUE, focus, textColor, rise * strength)
                    } else {
                        drawing.releaseInk()
                        drawing.drawRest(this, focus)
                    }
                }
            },
    )
}

// 上色比整行缩放更快进入高亮。沿同一曲线淡出，快速切句时颜色不会从中间跳变。
private fun lyricColor(text: Color, active: Color, emphasis: Float) =
    lerp(text, active, emphasis * (2f - emphasis))

private class LyricDrawing(
    val layout: TextLayoutResult,
    words: List<LyricsPreviewWord>,
    readings: LyricReadings?,
    em: Float,
) {
    val sweep = LyricSweep(layout, words, em)
    private val captions = readings?.captions(sweep.glyphs, layout.size.width).orEmpty()
    private val cells = sweep.glyphs.map {
        if (readings == null) it.bounds else it.bounds.copy(top = it.bounds.top + readings.height)
    }
    private val radius = minOf(em * 0.42f, sweep.width * 0.45f).coerceAtLeast(0.5f)
    private val timedWords = words.isNotEmpty()
    val timed = timedWords || captions.any { it.timing != null }
    private var lastPosition = Long.MIN_VALUE
    private var mask: LyricInk? = null

    fun prepareInk(scope: CacheDrawScope) {
        if (mask == null) mask = LyricInk.create(scope, layout.size) { drawRest(this, Color.White) }
    }

    fun releaseInk() {
        lastPosition = Long.MIN_VALUE
        mask = null
    }

    fun drawRest(scope: DrawScope, color: Color) {
        scope.drawText(layout, color = color)
        val reading = color.copy(alpha = color.alpha * 0.92f)
        for (caption in captions) caption.draw(scope, reading)
    }

    fun draw(scope: DrawScope, position: Long, sung: Color, waiting: Color, rise: Float) {
        // 拖动或跳转时旧句沿最后一次实际绘制的位置淡出，不能用目标时间重新点亮整行。
        if (position != Long.MIN_VALUE) lastPosition = position
        val now = lastPosition
        if (now == Long.MIN_VALUE) return drawRest(scope, sung)
        val ink = mask
        ink?.begin(scope, rise, sung, waiting)
        val distance = sweep.distanceAt(now)
        val edge = sweep.cursor(distance, radius)
        if (!timedWords) {
            scope.drawText(layout, color = sung)
        } else {
            for (index in sweep.glyphs.indices) {
                val glyph = sweep.glyphs[index]
                val bounds = glyph.bounds
                if (bounds.isEmpty) continue
                val lift = rise * sweep.liftAt(now, glyph)
                val x = glyph.screenX(edge)
                val fade = if (glyph.rtl) -radius else radius
                if (ink != null) {
                    ink.draw(scope, cells[index], lift, x, fade)
                } else {
                    scope.translate(top = -lift) {
                        clipRect(bounds.left, bounds.top, bounds.right, bounds.bottom) {
                            drawText(layout, brush = gradient(x, fade, sung, waiting))
                        }
                    }
                }
            }
        }
        for (caption in captions) {
            val lift = rise * sweep.liftAt(now, caption.base, caption.last)
            val timing = caption.timing
            val x: Float
            val fade: Float
            if (timing == null) {
                x = if (!timedWords) caption.bounds.right + radius else caption.base.screenX(edge)
                fade = if (caption.base.rtl && timedWords) -radius else radius
            } else {
                val half = minOf(radius / 2f, timing.width * 0.45f).coerceAtLeast(0.5f)
                val center = timing.cursor(timing.distanceAt(now), half)
                val rtl = timing.glyphs.firstOrNull()?.rtl == true
                x = caption.origin.x + (if (rtl) timing.width - center else center) * caption.scaleX
                fade = (if (rtl) -half else half) * caption.scaleX
            }
            if (ink != null) {
                ink.draw(scope, caption.bounds, lift, x, fade)
            } else {
                scope.translate(caption.origin.x, caption.origin.y - lift) {
                    scale(caption.scaleX, 1f, Offset.Zero) {
                        val local = (x - caption.origin.x) / caption.scaleX
                        drawText(caption.layout, brush = gradient(local, fade / caption.scaleX, sung, waiting))
                    }
                }
            }
        }
        ink?.end(scope)
    }
}

private fun gradient(x: Float, radius: Float, sung: Color, waiting: Color) =
    Brush.horizontalGradient(listOf(sung, waiting), startX = x - radius, endX = x + radius)
