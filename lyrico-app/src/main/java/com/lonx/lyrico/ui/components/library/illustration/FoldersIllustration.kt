package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate

private val back = Path().apply {
    moveTo(32f, 93f)
    lineTo(32f, 32f)
    quadraticTo(32f, 19f, 45f, 19f)
    lineTo(66f, 19f)
    cubicTo(76f, 19f, 77f, 30f, 87f, 30f)
    lineTo(136f, 30f)
    quadraticTo(148f, 30f, 148f, 43f)
    lineTo(148f, 93f)
    close()
}

internal val folderPocket = Path().apply {
    moveTo(36f, 46f)
    lineTo(144f, 46f)
    quadraticTo(158f, 46f, 156f, 60f)
    lineTo(150f, 99f)
    quadraticTo(148f, 111f, 135f, 111f)
    lineTo(45f, 111f)
    quadraticTo(32f, 111f, 30f, 99f)
    lineTo(24f, 60f)
    quadraticTo(22f, 46f, 36f, 46f)
    close()
}

internal fun DrawScope.drawFolder(colors: IllustrationPalette, lift: Float) {
    drawShadow(colors, width = 72f, y = 113f)
    drawPath(back, colors.shade)
    rotate(-10f, Offset(74f, 49f)) {
        drawTile(colors.honey, Offset(47f, 24f), Size(60f, 62f), 9f, colors.shadow)
        drawBar(59f, 34f, 26f, Color.White.copy(alpha = 0.8f), 3f)
    }
    translate(top = -lift) {
        rotate(9f, Offset(105f, 46f)) {
            drawTile(colors.mint, Offset(74f, 15f), Size(62f, 60f), 10f, colors.shadow)
            drawCircle(Color.White, 14f, Offset(114f, 36f), alpha = 0.34f)
            drawCircle(Color.White, 6.5f, Offset(114f, 36f), alpha = 0.9f)
        }
    }
    drawRaisedPath(folderPocket, colors.pocket, colors.shadow)
}

@Composable
fun FoldersIllustration(compact: Boolean = false) {
    AnimatedIllustrationCanvas(compact) { colors, phase ->
        drawFolder(colors, 4f * smoothWave(phase))
        drawNote(Offset(90f, 78f), 0.9f)
    }
}
