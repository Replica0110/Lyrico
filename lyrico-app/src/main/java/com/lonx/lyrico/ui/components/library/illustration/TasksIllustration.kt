package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate

@Composable
internal fun TasksIllustration(compact: Boolean) {
    EmptyStateCanvas(compact) { colors, motion ->
        rotate(9f, Offset(90f, 66f)) {
            drawRoundRect(colors.fresh, Offset(53f, 18f), Size(88f, 93f), CornerRadius(13f))
        }
        drawCard(colors, Offset(43f, 17f), Size(94f, 100f), 15f)
        drawCircle(colors.warm, 10f, Offset(90f, 15f))
        drawRoundRect(colors.warm, Offset(66f, 12f), Size(48f, 19f), CornerRadius(8f))
        drawCircle(Color.White, 3f, Offset(90f, 15f))
        repeat(3) { i ->
            val y = 49f + i * 22f
            drawLine(Color.White, Offset(60f, y), Offset(64f, y + 4f), 4f, StrokeCap.Round)
            drawLine(Color.White, Offset(64f, y + 4f), Offset(72f, y - 5f), 4f, StrokeCap.Round)
            val end = if (i == 2) 105f + 11f * motion else 119f
            drawLine(Color.White, Offset(85f, y), Offset(end, y), 6f, StrokeCap.Round, alpha = 0.85f)
        }
    }
}
