package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate

private val landscape = Path().apply {
    addRoundRect(RoundRect(38f, 29f, 130f, 97f, CornerRadius(7f)))
}
private val distantRidge = Path().apply {
    moveTo(38f, 84f)
    lineTo(95f, 61f)
    quadraticTo(102f, 58f, 108f, 61f)
    lineTo(130f, 74f)
    lineTo(130f, 97f)
    lineTo(38f, 97f)
    close()
}
private val nearRidge = Path().apply {
    moveTo(38f, 75f)
    lineTo(58f, 59f)
    quadraticTo(63f, 55f, 70f, 60f)
    lineTo(130f, 91f)
    lineTo(130f, 97f)
    lineTo(38f, 97f)
    close()
}
private val hills = Path().apply {
    moveTo(38f, 84f)
    cubicTo(74f, 94f, 95f, 70f, 130f, 76f)
    lineTo(130f, 97f)
    lineTo(38f, 97f)
    close()
}
private val sky = Brush.verticalGradient(listOf(Color(0xFF87DFFF), Color(0xFFEDFCFF)), 29f, 79f)

@Composable
fun CoverIllustration(compact: Boolean = false) {
    AnimatedIllustrationCanvas(compact) { colors, phase ->
        drawShadow(colors)
        rotate(11f, Offset(97f, 61f)) {
            drawTile(colors.primary, Offset(49f, 19f), Size(96f, 85f), 13f, colors.shadow)
        }
        rotate(-8f + 2f * smoothWave(phase), Offset(84f, 64f)) {
            drawTile(colors.paper, Offset(31f, 22f), Size(106f, 88f), 13f, colors.shadow)
            clipPath(landscape) {
                drawRect(sky)
                val sun = Offset(101f, 47f - 2f * smoothWave(phase))
                drawCircle(Color.White, 14f, sun, alpha = 0.36f)
                drawCircle(Color(0xFFFFBF49), 10f, sun)
                drawPath(distantRidge, colors.mint)
                drawPath(nearRidge, colors.primary)
                drawPath(hills, colors.shade, alpha = 0.85f)
            }
        }
    }
}
