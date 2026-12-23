package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate

@Composable
internal fun PluginsIllustration(compact: Boolean) {
    EmptyStateCanvas(compact) { colors, motion ->
        val tile = Size(46f, 46f)
        drawCard(colors, Offset(39f, 18f), tile, 12f)
        drawRoundRect(colors.fresh, Offset(39f, 72f), tile, CornerRadius(12f))
        drawCard(colors, Offset(93f, 72f), tile, 12f)
        translate(left = 4f * motion, top = -4f * motion) {
            rotate(12f + 6f * motion, Offset(122f, 35f)) {
                drawRoundRect(colors.warm, Offset(99f, 12f), tile, CornerRadius(12f))
                drawLine(Color.White, Offset(112f, 35f), Offset(132f, 35f), 5f, StrokeCap.Round)
                drawLine(Color.White, Offset(122f, 25f), Offset(122f, 45f), 5f, StrokeCap.Round)
            }
        }
    }
}
