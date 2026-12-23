package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate

private val lyricBubble = Path().apply {
    moveTo(48f, 23f)
    lineTo(132f, 23f)
    quadraticTo(152f, 23f, 152f, 43f)
    lineTo(152f, 80f)
    quadraticTo(152f, 100f, 132f, 100f)
    lineTo(83f, 100f)
    lineTo(61f, 116f)
    quadraticTo(54f, 121f, 54f, 113f)
    lineTo(54f, 100f)
    lineTo(48f, 100f)
    quadraticTo(28f, 100f, 28f, 80f)
    lineTo(28f, 43f)
    quadraticTo(28f, 23f, 48f, 23f)
    close()
}

@Composable
internal fun LyricsIllustration(compact: Boolean) {
    EmptyStateCanvas(compact) { colors, motion ->
        rotate(-7f, Offset(91f, 55f)) {
            drawRoundRect(colors.fresh, Offset(37f, 15f), Size(107f, 74f), CornerRadius(15f))
        }
        translate(top = 3f) { drawPath(lyricBubble, colors.shadow) }
        drawPath(lyricBubble, colors.front)
        translate(left = -26f, top = -20f - 3f * motion) {
            scale(0.84f, pivot = Offset(88f, 81f)) { drawMusicNotes() }
        }
        drawLine(Color.White, Offset(95f, 47f), Offset(131f, 47f), 6f, StrokeCap.Round)
        drawLine(colors.warm, Offset(95f, 61f), Offset(120f + 10f * motion, 61f), 6f, StrokeCap.Round)
        drawLine(Color.White, Offset(95f, 75f), Offset(114f, 75f), 6f, StrokeCap.Round, alpha = 0.72f)
    }
}
