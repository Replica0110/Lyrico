package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap

private val warning = Path().apply {
    moveTo(101f, 24f)
    lineTo(142f, 91f)
    cubicTo(148f, 101f, 143f, 109f, 132f, 109f)
    lineTo(48f, 109f)
    cubicTo(37f, 109f, 32f, 101f, 38f, 91f)
    lineTo(79f, 24f)
    cubicTo(85f, 14f, 95f, 14f, 101f, 24f)
    close()
}

@Composable
fun LoadErrorIllustration(compact: Boolean = false) {
    AnimatedIllustrationCanvas(compact) { colors, phase ->
        drawShadow(colors)
        drawRaisedPath(warning, colors.honey, colors.shadow)
        val offset = 2.5f * smoothWave(phase)
        drawLine(Color.White, Offset(90f, 45f - offset), Offset(90f, 70f - offset), 10f, StrokeCap.Round)
        drawCircle(Color.White, 5.5f, Offset(90f, 89f))
    }
}
