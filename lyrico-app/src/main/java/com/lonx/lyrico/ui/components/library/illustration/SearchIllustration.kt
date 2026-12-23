package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate

@Composable
internal fun SearchIllustration(compact: Boolean) {
    EmptyStateCanvas(compact) { colors, motion ->
        val lens = Offset(78f, 54f)
        rotate(5f * motion - 3f, lens) {
            drawLine(colors.shade, Offset(104f, 80f), Offset(132f, 108f), 20f, StrokeCap.Round)
            drawLine(colors.warm, Offset(115f, 91f), Offset(132f, 108f), 20f, StrokeCap.Round)
            drawLine(colors.fresh, Offset(108f, 98f), Offset(122f, 84f), 6f, StrokeCap.Round)
            drawCircle(colors.shadow, 46f, lens + Offset(0f, 3f))
            drawCircle(colors.front, 46f, lens)
            drawCircle(Color.White, 37f, lens, alpha = 0.35f, style = Stroke(4f))
            repeat(5) { i ->
                val x = 56f + i * 11f
                val height = when (i) {
                    1 -> 17f - 6f * motion
                    2 -> 11f + 8f * motion
                    3 -> 14f - 5f * motion
                    else -> 5f
                }
                drawLine(Color.White, Offset(x, 54f - height), Offset(x, 54f + height), 6f, StrokeCap.Round)
            }
        }
    }
}
