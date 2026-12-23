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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp

@Composable
internal fun TagScanIllustration(scanning: Boolean, compact: Boolean) {
    val sweep = if (scanning) rememberIllustrationPhase(2000) else null
    val width = if (compact) 120.dp else 180.dp
    IllustrationCanvas(Modifier.size(width, width * 0.7f)) { colors ->
        drawMusicFolder(colors)
        if (scanning) {
            drawScanLine(colors, scanPhase = sweep?.value ?: 0.55f)
        } else {
            drawMusicNotes()
        }
    }
}

private val beam = Brush.verticalGradient(
    colors = listOf(Color.White.copy(alpha = 0f), Color.White.copy(alpha = 0.36f)),
    startY = -22f,
    endY = 0f,
)

private fun DrawScope.drawScanLine(colors: IllustrationPalette, scanPhase: Float) {
    // 扫描线只表示正在读取。真实的文件进度由下方进度条呈现。
    val y = 22f + 93f * (scanPhase / 0.84f).coerceAtMost(1f)
    val opacity = (minOf(scanPhase, 0.9f - scanPhase) * 12f).coerceIn(0f, 1f)
    drawMusicNotes(alpha = 0.66f)
    clipRect(right = 180f, bottom = y) {
        drawMusicNotes(alpha = ((1f - scanPhase) * 8f).coerceAtMost(1f))
    }
    if (opacity > 0f) {
        translate(top = y) {
            drawLine(colors.accent, Offset(5f, 0f), Offset(175f, 0f), 3f, StrokeCap.Round, alpha = opacity)
        }
        clipFolderPocket {
            translate(top = y) {
                drawRect(beam, Offset(0f, -22f), Size(180f, 22f), alpha = opacity)
                drawLine(Color.White, Offset.Zero, Offset(180f, 0f), 2f, alpha = opacity)
            }
        }
    }
}
