package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate

private val coverFrame = Path().apply {
    addRoundRect(RoundRect(29f, 26f, 151f, 115f, CornerRadius(16f)))
}

private val mountains = Path().apply {
    moveTo(24f, 95f)
    lineTo(54f, 68f)
    quadraticTo(61f, 62f, 68f, 68f)
    lineTo(91f, 88f)
    lineTo(114f, 72f)
    quadraticTo(121f, 67f, 128f, 73f)
    lineTo(155f, 98f)
    lineTo(155f, 120f)
    lineTo(24f, 120f)
    close()
}

@Composable
internal fun CoverIllustration(compact: Boolean) {
    EmptyStateCanvas(compact) { colors, motion ->
        rotate(-9f, Offset(90f, 61f)) {
            drawRoundRect(colors.fresh, Offset(34f, 16f), Size(112f, 85f), CornerRadius(14f))
        }
        translate(top = 3f) { drawPath(coverFrame, colors.shadow) }
        drawPath(coverFrame, colors.front)
        drawCircle(colors.warm, 12f, Offset(106f, 54f - 5f * motion))
        clipPath(coverFrame) {
            drawPath(mountains, Color.White, alpha = 0.85f)
        }
    }
}
