package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap

@Composable
internal fun LogsIllustration(compact: Boolean) {
    EmptyStateCanvas(compact) { colors, motion ->
        drawCard(colors, Offset(26f, 16f), Size(128f, 95f), 16f)
        drawCircle(colors.warm, 5f, Offset(44f, 34f))
        drawCircle(colors.fresh, 5f, Offset(60f, 34f))
        drawCircle(Color.White, 5f, Offset(76f, 34f), alpha = 0.68f)
        drawLine(Color.White, Offset(26f, 51f), Offset(154f, 51f), 2f, alpha = 0.28f)
        drawLine(Color.White, Offset(48f, 68f), Offset(63f, 80f), 6f, StrokeCap.Round)
        drawLine(Color.White, Offset(63f, 80f), Offset(48f, 92f), 6f, StrokeCap.Round)
        drawLine(Color.White, Offset(79f, 92f), Offset(106f, 92f), 6f, StrokeCap.Round, alpha = 1f - motion * 0.82f)
    }
}
