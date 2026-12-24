package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate

@Composable
fun PluginsIllustration(compact: Boolean = false) {
    AnimatedIllustrationCanvas(compact) { colors, phase ->
        drawShadow(colors)
        val tile = Size(41f, 41f)
        drawTile(colors.primary, Offset(45f, 20f), tile, 12f, colors.shadow)
        drawTile(colors.mint, Offset(45f, 68f), tile, 12f, colors.shadow)
        drawTile(colors.primary, Offset(93f, 68f), tile, 12f, colors.shadow)
        val lift = 1f - smoothWave(phase)
        translate(left = 8f * lift, top = -8f * lift) {
            rotate(13f * lift, Offset(113.5f, 40.5f)) {
                drawTile(colors.honey, Offset(93f, 20f), tile, 12f, colors.shadow)
                drawBar(104.5f, 40.5f, 18f, Color.White)
                drawLine(Color.White, Offset(113.5f, 31.5f), Offset(113.5f, 49.5f), 5f, StrokeCap.Round)
            }
        }
    }
}
