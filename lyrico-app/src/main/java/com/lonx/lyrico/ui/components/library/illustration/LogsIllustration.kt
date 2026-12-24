package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap

@Composable
fun LogsIllustration(compact: Boolean = false) {
    AnimatedIllustrationCanvas(compact, durationMillis = 2000) { colors, phase ->
        drawShadow(colors, width = 70f)
        drawTile(colors.primary, Offset(27f, 19f), Size(114f, 84f), 14f, colors.shadow)
        drawCircle(Color(0xFFFFDA78), 3.5f, Offset(41f, 31f))
        drawCircle(Color(0xFF95FFE3), 3.5f, Offset(53f, 31f))
        drawCircle(Color.White, 3.5f, Offset(65f, 31f))
        drawBar(28f, 42f, 112f, Color.White.copy(alpha = 0.4f), 1.4f)
        drawLine(Color.White, Offset(45f, 60f), Offset(58f, 72f), 5.5f, StrokeCap.Round)
        drawLine(Color.White, Offset(58f, 72f), Offset(45f, 84f), 5.5f, StrokeCap.Round)
        drawBar(71f, 84f, 16f, Color.White.copy(alpha = 1f - 0.82f * smoothWave(phase)), 5.5f)

        val clock = Offset(128f, 89f)
        drawCircle(colors.shadow, 25f, clock + Offset(0f, 2.5f))
        drawCircle(colors.honey, 25f, clock)
        drawCircle(colors.paper, 19.5f, clock)
        drawLine(colors.shade, clock, Offset(128f, 78f), 4f, StrokeCap.Round)
        drawLine(colors.shade, clock, Offset(137f, 94f), 4f, StrokeCap.Round)
    }
}
