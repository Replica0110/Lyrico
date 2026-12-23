package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp

@Composable
internal fun AlbumsIllustration(compact: Boolean) {
    EmptyStateCanvas(compact) { colors, motion ->
        val disc = Offset(117f + 5f * motion, 65f)
        drawCircle(lerp(colors.shade, Color.Black, 0.58f), 49f, disc)
        drawCircle(Color.White, 41f, disc, alpha = 0.18f, style = Stroke(2f))
        drawCircle(Color.White, 35f, disc, alpha = 0.13f, style = Stroke(2f))
        drawCircle(colors.warm, 21f, disc)
        drawCircle(Color.White, 5f, disc)
        rotate(-8f, Offset(68f, 63f)) {
            drawRoundRect(colors.fresh, Offset(23f, 16f), Size(87f, 92f), CornerRadius(13f))
        }
        drawCard(colors, Offset(20f, 25f), Size(91f, 91f), 14f)
        val center = Offset(65.5f, 70.5f)
        drawCircle(Color.White, 31f, center, alpha = 0.20f)
        drawCircle(Color.White, 23f, center, alpha = 0.37f, style = Stroke(3f))
        drawCircle(Color.White, 11f, center)
    }
}
