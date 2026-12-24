package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color

@Composable
fun ListIllustration(compact: Boolean = false) {
    AnimatedIllustrationCanvas(compact) { colors, phase ->
        drawShadow(colors)
        repeat(3) { i ->
            val y = 20f + i * 32f
            val x = if (i == 1) 39f + 6f * smoothWave(phase) else 31f
            val active = i == 1
            drawTile(if (active) colors.primary else colors.paper, Offset(x, y), Size(108f, 25f), 9f, colors.shadow)
            val dot = when (i) {
                0 -> colors.honey
                1 -> colors.paper
                else -> colors.mint
            }
            drawCircle(dot, 5.5f, Offset(x + 15f, y + 12.5f))
            drawBar(x + 30f, y + 12.5f, 60f - i * 9f, if (active) Color.White else colors.line)
        }
    }
}
