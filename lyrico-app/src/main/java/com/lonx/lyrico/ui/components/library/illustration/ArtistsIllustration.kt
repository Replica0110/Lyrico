package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate

@Composable
internal fun ArtistsIllustration(compact: Boolean) {
    EmptyStateCanvas(compact) { colors, motion ->
        drawCircle(colors.shadow, 52f, Offset(90f, 68f))
        drawCircle(colors.front, 52f, Offset(90f, 65f))
        drawArc(Color.White, 180f, 180f, false, Offset(51f, 24f), Size(78f, 82f), style = Stroke(6f))
        translate(top = -3f * motion) {
            drawCircle(Color.White, 17f, Offset(90f, 61f))
            drawArc(Color.White, 180f, 180f, true, Offset(62f, 84f), Size(56f, 38f))
            drawRoundRect(colors.warm, Offset(35f, 57f), Size(22f, 34f), CornerRadius(10f))
            drawRoundRect(colors.fresh, Offset(123f, 57f), Size(22f, 34f), CornerRadius(10f))
        }
    }
}
