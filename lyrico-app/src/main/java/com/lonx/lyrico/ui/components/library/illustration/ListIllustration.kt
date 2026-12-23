package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.translate

@Composable
internal fun ListIllustration(compact: Boolean) {
    EmptyStateCanvas(compact) { colors, motion ->
        repeat(3) { i ->
            val y = 14f + i * 36f
            val shift = if (i == 1) 5f + 5f * motion else -4f
            translate(left = 29f + shift) {
                drawCard(colors, Offset(0f, y), Size(122f, 28f), 10f)
                val dot = when (i) {
                    0 -> colors.warm
                    1 -> colors.fresh
                    else -> Color.White
                }
                drawCircle(dot, 6f, Offset(17f, y + 14f))
                val end = when (i) {
                    0 -> 101f
                    1 -> 87f
                    else -> 72f
                }
                drawLine(Color.White, Offset(34f, y + 14f), Offset(end, y + 14f), 6f, StrokeCap.Round, alpha = 0.88f)
            }
        }
    }
}
