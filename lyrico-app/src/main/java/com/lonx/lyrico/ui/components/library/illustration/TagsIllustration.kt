package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate

private val tag = Path().apply {
    moveTo(56f, 31f)
    lineTo(78f, 31f)
    quadraticTo(84f, 31f, 89f, 36f)
    lineTo(131f, 78f)
    quadraticTo(139f, 86f, 131f, 94f)
    lineTo(108f, 117f)
    quadraticTo(100f, 125f, 92f, 117f)
    lineTo(50f, 75f)
    quadraticTo(45f, 70f, 45f, 64f)
    lineTo(45f, 42f)
    quadraticTo(45f, 31f, 56f, 31f)
    close()
}

@Composable
fun TagsIllustration(compact: Boolean = false) {
    AnimatedIllustrationCanvas(compact) { colors, phase ->
        drawShadow(colors, width = 50f)
        translate(top = -9f) {
            rotate(-20f - 5f * smoothWave(phase), Offset(62f, 48f)) {
                drawRaisedPath(tag, colors.mint, colors.shadow)
            }
            drawRaisedPath(tag, colors.primary, colors.shadow)
            drawCircle(colors.shade, 9f, Offset(63f, 49f))
            drawCircle(Color.White, 6f, Offset(63f, 49f))
            rotate(-45f, Offset(94f, 78f)) {
                drawBar(80f, 73f, 28f, Color.White)
                drawBar(80f, 84f, 18f, Color.White.copy(alpha = 0.75f))
            }
        }
    }
}
