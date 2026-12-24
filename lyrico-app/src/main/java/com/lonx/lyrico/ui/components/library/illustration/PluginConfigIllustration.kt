package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color

@Composable
fun PluginConfigIllustration(compact: Boolean = false) {
    AnimatedIllustrationCanvas(compact) { colors, phase ->
        drawShadow(colors)
        drawTile(colors.primary, Offset(36f, 20f), Size(108f, 86f), 18f, colors.shadow)
        repeat(3) { i ->
            val y = 42f + i * 21f
            val x = when (i) {
                0 -> 73f
                1 -> 117f - 14f * smoothWave(phase)
                else -> 89f
            }
            drawBar(56f, y, 68f, Color.White.copy(alpha = 0.6f), 4.5f)
            drawCircle(colors.shadow, 8.5f, Offset(x, y + 2f))
            drawCircle(if (i == 1) colors.honey else colors.paper, 8.5f, Offset(x, y))
        }
    }
}
