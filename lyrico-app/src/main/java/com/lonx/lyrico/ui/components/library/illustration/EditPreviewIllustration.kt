package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate

@Composable
fun EditPreviewIllustration(compact: Boolean = false) {
    AnimatedIllustrationCanvas(compact) { colors, phase ->
        drawShadow(colors)
        rotate(-6f, Offset(79f, 63f)) {
            drawTile(colors.primary, Offset(40f, 15f), Size(78f, 94f), 13f, colors.shadow)
            drawTile(colors.paper, Offset(47f, 22f), Size(64f, 80f), 8f, colors.shadow)
            drawBar(58f, 39f, 33f, colors.shade)
            drawBar(58f, 53f, 42f, colors.line)
            drawBar(58f, 67f, 28f, colors.line)
            drawBar(58f, 89f, 23f + 12f * smoothWave(phase), colors.shade, 3.5f)
        }
        translate(left = 12f * smoothWave(phase), top = -1.2f * sineWave(phase * 2f)) {
            rotate(36f, Offset(108f, 64f)) {
                drawPath(tip, Color(0xFFFFDDAC))
                drawPath(lead, colors.ink)
                drawTile(colors.honey, Offset(98f, 23f), Size(20f, 57f), 5f, colors.shadow)
                drawBar(100f, 35f, 16f, Color.White, 4f)
            }
        }
    }
}

private val tip = Path().apply {
    moveTo(98f, 75f)
    lineTo(108f, 97f)
    lineTo(118f, 75f)
    close()
}
private val lead = Path().apply {
    moveTo(104f, 88f)
    lineTo(108f, 97f)
    lineTo(112f, 88f)
    close()
}
