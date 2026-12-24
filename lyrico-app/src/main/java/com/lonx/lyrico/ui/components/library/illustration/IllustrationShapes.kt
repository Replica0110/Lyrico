package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun smoothWave(phase: Float): Float = 0.5f - 0.5f * cos(phase * 2f * PI.toFloat())

internal fun sineWave(phase: Float): Float = sin(phase * 2f * PI.toFloat())

private val rim = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.68f), Color.White.copy(alpha = 0.07f)),
    startY = 12f,
    endY = 98f,
)
private val edge = Stroke(1.25f)

internal fun DrawScope.drawShadow(colors: IllustrationPalette, width: Float = 61f, y: Float = 112f) {
    translate(90f, y) {
        scale(width, 8f, Offset.Zero) { drawCircle(colors.ground, 1f, Offset.Zero) }
    }
}

internal fun DrawScope.drawTile(
    fill: Brush,
    topLeft: Offset,
    size: Size,
    radius: Float,
    shadow: Color,
) {
    val corners = CornerRadius(radius)
    drawRoundRect(shadow, topLeft + Offset(0f, 2.5f), size, corners)
    drawRoundRect(fill, topLeft, size, corners)
    drawRoundRect(rim, topLeft, size, corners, style = edge)
}

internal fun DrawScope.drawRaisedPath(path: Path, fill: Brush, shadow: Color) {
    translate(top = 2.5f) { drawPath(path, shadow) }
    drawPath(path, fill)
    drawPath(path, rim, style = edge)
}

private val note = Path().apply {
    moveTo(-13f, 6f)
    lineTo(-13f, -12f)
    quadraticTo(-13f, -16f, -9f, -17f)
    lineTo(16f, -22f)
    quadraticTo(21f, -23f, 21f, -18f)
    lineTo(21f, 8f)
    cubicTo(21f, 18f, 4f, 20f, 4f, 11f)
    cubicTo(4f, 6f, 9f, 3f, 15f, 3f)
    lineTo(15f, -12f)
    lineTo(-7f, -7.5f)
    lineTo(-7f, 13f)
    cubicTo(-7f, 23f, -24f, 25f, -24f, 16f)
    cubicTo(-24f, 11f, -20f, 8f, -13f, 8f)
    close()
}

internal fun DrawScope.drawNote(center: Offset, factor: Float, alpha: Float = 1f) {
    translate(center.x + factor, center.y) {
        scale(factor, Offset.Zero) {
            translate(top = 1.6f) { drawPath(note, Color.Black, alpha = 0.1f * alpha) }
            drawPath(note, Color.White, alpha = alpha)
        }
    }
}

private val glint = Path().apply {
    moveTo(0f, -1f)
    cubicTo(0.16f, -0.28f, 0.25f, -0.19f, 0.86f, 0f)
    cubicTo(0.25f, 0.19f, 0.16f, 0.28f, 0f, 1f)
    cubicTo(-0.16f, 0.28f, -0.25f, 0.19f, -0.86f, 0f)
    cubicTo(-0.25f, -0.19f, -0.16f, -0.28f, 0f, -1f)
    close()
}

internal fun DrawScope.drawGlint(center: Offset, radius: Float, color: Color = Color.White) {
    translate(center.x, center.y) { scale(radius, Offset.Zero) { drawPath(glint, color) } }
}

internal fun DrawScope.drawBar(x: Float, y: Float, length: Float, color: Color, width: Float = 5f) {
    drawLine(color, Offset(x, y), Offset(x + length, y), width, StrokeCap.Round)
}
