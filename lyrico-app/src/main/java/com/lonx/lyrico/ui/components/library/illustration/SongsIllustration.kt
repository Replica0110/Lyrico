package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate

@Composable
fun SongsIllustration(compact: Boolean = false) {
    AnimatedIllustrationCanvas(compact) { colors, phase ->
        drawShadow(colors)
        val lift = 3f * smoothWave(phase)
        rotate(13f + lift, Offset(100f, 64f)) {
            drawTile(colors.mint, Offset(54f, 18f), Size(88f, 88f), 19f, colors.shadow)
        }
        translate(top = -lift) {
            rotate(-8f + 2f * sineWave(phase), Offset(84f, 65f)) {
                drawTile(colors.primary, Offset(38f, 20f), Size(92f, 92f), 21f, colors.shadow)
                drawNote(Offset(84f, 66f), 1.26f)
            }
        }
        drawGlint(Offset(148f, 25f), 12f - lift, Color(0xFFFFBB38))
        drawGlint(Offset(158f, 41f), 4.5f + lift * 0.4f, Color(0xFFFFD464))
    }
}
