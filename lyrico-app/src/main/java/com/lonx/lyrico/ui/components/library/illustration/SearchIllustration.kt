package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke

private val rimLight = Stroke(3.5f, cap = StrokeCap.Round)

@Composable
fun SearchIllustration(compact: Boolean = false) {
    AnimatedIllustrationCanvas(compact) { colors, phase ->
        drawShadow(colors, width = 53f)
        val lens = Offset(79f, 53f)
        drawLine(colors.shade, Offset(105f, 79f), Offset(125f, 99f), 13f, StrokeCap.Round)
        drawLine(colors.honey, Offset(117f, 91f), Offset(133f, 107f), 21f, StrokeCap.Round)
        drawLine(Color.White, Offset(121f, 89f), Offset(135f, 103f), 3f, StrokeCap.Round, alpha = 0.38f)
        drawCircle(colors.shadow, 43f, lens + Offset(0f, 3f))
        drawCircle(colors.primary, 43f, lens)
        drawCircle(colors.paper, 35.5f, lens)
        drawCircle(colors.sky, 33f, lens, alpha = 0.38f)
        drawArc(Color.White, 204f, 54f, false, Offset(51f, 25f), Size(56f, 56f), style = rimLight)
        repeat(5) { i ->
            val x = 59f + 10f * i
            val h = when (i) {
                0, 4 -> 4f
                2 -> 14f
                else -> 9f
            } + 4f * smoothWave(2f * phase - i * 0.18f)
            drawLine(colors.primary, Offset(x, 54f - h), Offset(x, 54f + h), 6f, StrokeCap.Round)
        }
    }
}
