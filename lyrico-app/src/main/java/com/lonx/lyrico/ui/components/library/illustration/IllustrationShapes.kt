package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope

internal fun DrawScope.drawCard(colors: IllustrationPalette, topLeft: Offset, size: Size, radius: Float) {
    val corners = CornerRadius(radius)
    drawRoundRect(colors.shadow, topLeft + Offset(0f, 3f), size, corners)
    drawRoundRect(colors.front, topLeft, size, corners)
}

private val notes = Path().apply {
    moveTo(76.5f, 90f)
    cubicTo(65f, 87f, 60f, 102f, 73f, 102f)
    cubicTo(78f, 102f, 81.5f, 99f, 81.5f, 95f)
    lineTo(81.5f, 72f)
    lineTo(104.5f, 67f)
    lineTo(104.5f, 84f)
    cubicTo(93f, 81f, 88f, 96f, 101f, 96f)
    cubicTo(106f, 96f, 109.5f, 93f, 109.5f, 89f)
    lineTo(109.5f, 63f)
    quadraticTo(109.5f, 58.5f, 105f, 59.5f)
    lineTo(80f, 65f)
    quadraticTo(76.5f, 66f, 76.5f, 69f)
    close()
}

internal fun DrawScope.drawMusicNotes(alpha: Float = 1f) {
    drawPath(notes, Color.White, alpha = alpha)
}
