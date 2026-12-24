package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate

private val bust = Path().apply {
    moveTo(-21f, 26f)
    cubicTo(-20f, 8f, 20f, 8f, 21f, 26f)
    quadraticTo(21f, 30f, 16f, 30f)
    lineTo(-16f, 30f)
    quadraticTo(-21f, 30f, -21f, 26f)
    close()
}

internal fun DrawScope.drawPortrait(center: Offset, factor: Float) {
    translate(center.x, center.y) {
        scale(factor, Offset.Zero) {
            drawCircle(Color.White, 10.5f, Offset(0f, -2f))
            drawPath(bust, Color.White)
        }
    }
}

@Composable
fun ArtistPosterIllustration(compact: Boolean = false) {
    AnimatedIllustrationCanvas(compact) { colors, phase ->
        drawShadow(colors, width = 54f)
        rotate(12f, Offset(100f, 62f)) {
            drawTile(colors.mint, Offset(60f, 17f), Size(78f, 88f), 12f, colors.shadow)
        }
        rotate(-8f + 2f * sineWave(phase), Offset(83f, 63f)) {
            drawTile(colors.paper, Offset(42f, 16f), Size(82f, 96f), 12f, colors.shadow)
            drawTile(colors.primary, Offset(48f, 22f), Size(70f, 70f), 8f, colors.shadow)
            drawPortrait(Offset(83f, 46f), 1.26f)
            drawBar(71f, 102f, 24f, colors.line, 3.5f)
        }
        drawGlint(Offset(145f, 23f), 11f + 3f * smoothWave(phase), Color(0xFFFFBF3D))
    }
}
