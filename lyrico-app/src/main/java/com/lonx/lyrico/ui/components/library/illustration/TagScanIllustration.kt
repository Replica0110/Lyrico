package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp

@Composable
fun TagScanIllustration(scanning: Boolean, compact: Boolean = false) {
    val sweep = if (scanning) rememberIllustrationPhase(2000) else null
    val width = if (compact) 120.dp else 180.dp
    IllustrationCanvas(Modifier.size(width, width * 0.7f)) { colors ->
        drawFolder(colors, 0f)
        drawNote(Offset(90f, 78f), 0.9f, alpha = if (scanning) 0.65f else 1f)
        if (scanning) drawScanLine(colors, sweep?.value ?: 0.5f)
    }
}

private val beam = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0f), Color.White.copy(alpha = 0.45f)), -22f, 0f,
)

private fun DrawScope.drawScanLine(colors: IllustrationPalette, phase: Float) {
    val y = 19f + 94f * phase
    val opacity = (minOf(phase, 1f - phase) * 9f).coerceIn(0f, 1f)
    if (opacity <= 0f) return
    clipRect(0f, 0f, 180f, y) { drawNote(Offset(90f, 78f), 0.9f, opacity) }
    drawLine(colors.shade, Offset(14f, y), Offset(166f, y), 3f, StrokeCap.Round, alpha = opacity)
    clipPath(folderPocket) {
        translate(top = y) {
            drawRect(beam, Offset(0f, -22f), Size(180f, 22f), alpha = opacity)
            drawBar(19f, 0f, 142f, Color.White.copy(alpha = opacity), 2f)
        }
    }
}
