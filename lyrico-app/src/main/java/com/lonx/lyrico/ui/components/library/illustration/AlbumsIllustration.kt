package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate

private val sleeve = Path().apply {
    addRoundRect(RoundRect(28f, 28f, 104f, 104f, CornerRadius(7f)))
}
private val sunset = Brush.verticalGradient(
    listOf(Color(0xFFFF9377), Color(0xFFFFDF87), Color(0xFFFFB254)), 28f, 77f,
)
private val waves = Path().apply {
    moveTo(28f, 70f)
    cubicTo(53f, 53f, 75f, 79f, 104f, 63f)
    lineTo(104f, 104f)
    lineTo(28f, 104f)
    close()
}
private val grooves = Stroke(0.9f)
private val recordSheen = Brush.sweepGradient(
    listOf(
        Color(0xFF273456), Color(0xFF647298), Color(0xFF293459), Color(0xFF192446),
        Color(0xFF273456), Color(0xFF647298), Color(0xFF293459), Color(0xFF192446), Color(0xFF273456),
    ),
    center = Offset.Zero,
)

private fun DrawScope.drawRecord(colors: IllustrationPalette, center: Offset, phase: Float) {
    translate(center.x, center.y) {
        drawCircle(colors.ink, 44f, Offset.Zero)
        rotate(phase * 360f, Offset.Zero) {
            drawCircle(recordSheen, 42.5f, Offset.Zero)
            repeat(5) {
                drawCircle(Color.White, 23f + it * 4f, Offset.Zero, alpha = 0.16f, style = grooves)
            }
        }
        drawCircle(Color(0xFFFFB554), 17.5f, Offset.Zero)
        drawCircle(Color(0xFFFFDC82), 13.5f, Offset.Zero, style = grooves)
        drawCircle(colors.ink, 4f, Offset.Zero)
    }
}

@Composable
fun AlbumsIllustration(compact: Boolean = false) {
    AnimatedIllustrationCanvas(compact) { colors, phase ->
        drawShadow(colors, width = 72f)
        val slide = 5f * smoothWave(phase)
        drawRecord(colors, Offset(118f + slide, 62f), phase)
        rotate(-5f, Offset(66f, 66f)) {
            drawTile(colors.primary, Offset(22f, 22f), Size(88f, 88f), 11f, colors.shadow)
            clipPath(sleeve) {
                drawRect(sunset)
                drawCircle(Color(0xFFFFF9DE), 18f, Offset(65f, 61f))
                drawPath(waves, colors.primary)
                translate(top = 9f) { drawPath(waves, colors.shade, alpha = 0.65f) }
                translate(top = 18f) { drawPath(waves, colors.shade) }
            }
        }
    }
}
