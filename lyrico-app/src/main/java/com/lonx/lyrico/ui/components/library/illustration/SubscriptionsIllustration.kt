package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate

private val antennaStroke = Stroke(7.5f, cap = StrokeCap.Round)

@Composable
fun SubscriptionsIllustration(compact: Boolean = false) {
    AnimatedIllustrationCanvas(compact) { colors, phase ->
        drawShadow(colors)
        rotate(9f, Offset(96f, 60f)) {
            drawTile(colors.primary, Offset(54f, 16f), Size(84f, 84f), 18f, colors.shadow)
        }
        rotate(-6f, Offset(84f, 66f)) {
            drawTile(colors.honey, Offset(41f, 23f), Size(86f, 86f), 19f, colors.shadow)
            drawCircle(Color.White, 6f, Offset(63f, 87f))
            repeat(2) { i ->
                val radius = 22f + 20f * i
                drawArc(
                    Color.White, 270f, 90f, false, Offset(63f - radius, 87f - radius),
                    Size(2f * radius, 2f * radius),
                    alpha = 0.62f + 0.38f * smoothWave(2f * phase - i * 0.22f),
                    style = antennaStroke,
                )
            }
        }
    }
}
