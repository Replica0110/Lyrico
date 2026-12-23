package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate

@Composable
internal fun SongsIllustration(compact: Boolean) {
    EmptyStateCanvas(compact) { colors, motion ->
        rotate(-12f, Offset(78f, 66f)) {
            drawRoundRect(colors.warm, Offset(33f, 19f), Size(90f, 90f), CornerRadius(15f))
        }
        rotate(12f + 3f * motion, Offset(102f, 66f)) {
            drawRoundRect(colors.fresh, Offset(57f, 19f), Size(90f, 90f), CornerRadius(15f))
        }
        drawCard(colors, Offset(42f, 23f), Size(96f, 96f), 18f)
        translate(left = 2f, top = -9f - 4f * motion) {
            rotate(4f * motion, Offset(88f, 81f)) {
                scale(1.34f, pivot = Offset(88f, 81f)) { drawMusicNotes() }
            }
        }
    }
}
