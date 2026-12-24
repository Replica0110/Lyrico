package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap

@Composable
fun TasksIllustration(compact: Boolean = false) {
    AnimatedIllustrationCanvas(compact) { colors, phase ->
        drawShadow(colors, width = 53f)
        drawTile(colors.primary, Offset(48f, 18f), Size(84f, 94f), 13f, colors.shadow)
        drawTile(colors.paper, Offset(55f, 25f), Size(70f, 80f), 8f, colors.shadow)
        drawCircle(colors.honey, 9f, Offset(90f, 17f))
        drawCircle(Color.White, 3f, Offset(90f, 15f))
        drawTile(colors.honey, Offset(69f, 18f), Size(42f, 15f), 6f, colors.shadow)
        repeat(3) { i ->
            val y = 49f + i * 21f
            drawBar(84f, y, if (i == 2) 21f else 29f, colors.line)
            drawCircle(colors.mint, 8f, Offset(70f, y))
            val alpha = if (i == 2) smoothWave(phase) else 1f
            drawLine(Color.White, Offset(66.5f, y), Offset(69f, y + 2.5f), 2.5f, StrokeCap.Round, alpha = alpha)
            drawLine(Color.White, Offset(69f, y + 2.5f), Offset(74f, y - 2.5f), 2.5f, StrokeCap.Round, alpha = alpha)
        }
    }
}
