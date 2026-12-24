package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate

private val bubble = Path().apply {
    moveTo(51f, 24f)
    lineTo(129f, 24f)
    quadraticTo(148f, 24f, 148f, 43f)
    lineTo(148f, 77f)
    quadraticTo(148f, 96f, 129f, 96f)
    lineTo(83f, 96f)
    lineTo(62f, 111f)
    quadraticTo(56f, 115f, 56f, 108f)
    lineTo(56f, 96f)
    lineTo(51f, 96f)
    quadraticTo(32f, 96f, 32f, 77f)
    lineTo(32f, 43f)
    quadraticTo(32f, 24f, 51f, 24f)
    close()
}

@Composable
fun LyricsIllustration(compact: Boolean = false) {
    AnimatedIllustrationCanvas(compact) { colors, phase ->
        drawShadow(colors)
        rotate(-7f, Offset(90f, 51f)) {
            drawTile(colors.mint, Offset(40f, 17f), Size(98f, 61f), 14f, colors.shadow)
        }
        drawRaisedPath(bubble, colors.primary, colors.shadow)
        drawNote(Offset(66f, 61f - 2f * sineWave(phase)), 0.78f)
        drawBar(96f, 46f, 29f, Color.White)
        drawBar(96f, 60f, 35f, Color.White.copy(alpha = 0.42f))
        drawBar(96f, 60f, 8f + 27f * smoothWave(phase), Color(0xFFFFDA70))
        drawBar(96f, 74f, 20f, Color.White.copy(alpha = 0.8f))
    }
}
