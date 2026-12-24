package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke

@Composable
fun ArtistsIllustration(compact: Boolean = false) {
    AnimatedIllustrationCanvas(compact) { colors, phase ->
        drawShadow(colors, width = 43f)
        // 左右声级随节拍交替，麦克风底座保持静止。
        repeat(2) { channel ->
            val side = if (channel == 0) -1f else 1f
            repeat(3) { i ->
                val x = 90f + side * (42f + i * 9f)
                val height = 4f + (13f - 4f * i) * smoothWave(phase * 2f + i * 0.16f + side * 0.09f)
                drawLine(
                    if (i == 1) colors.honey else colors.mint,
                    Offset(x, 53f - height), Offset(x, 53f + height), 5.5f, StrokeCap.Round,
                )
            }
        }
        drawLine(colors.primary, Offset(90f, 84f), Offset(90f, 105f), 9f)
        drawLine(colors.primary, Offset(70f, 106f), Offset(110f, 106f), 8f, StrokeCap.Round)
        drawPath(micStand, colors.primary, style = standStroke)
        drawTile(colors.primary, Offset(67f, 13f), Size(46f, 65f), 23f, colors.shadow)
        repeat(3) { i ->
            val length = if (i == 1) 10f else 8f
            val y = 30f + i * 9f
            drawBar(69f, y, length, Color.White, 4f)
            drawBar(111f - length, y, length, Color.White, 4f)
        }
        drawCircle(Color.White, 4f, Offset(90f, 64f))
    }
}

private val micStand = Path().apply {
    moveTo(58f, 53f)
    lineTo(58f, 56f)
    cubicTo(58f, 99f, 122f, 99f, 122f, 56f)
    lineTo(122f, 53f)
}
private val standStroke = Stroke(6.5f, cap = StrokeCap.Round)
