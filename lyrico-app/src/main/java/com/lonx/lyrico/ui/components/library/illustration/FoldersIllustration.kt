package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate

@Composable
internal fun FoldersIllustration(compact: Boolean) {
    EmptyStateCanvas(compact) { colors, motion ->
        drawMusicFolder(colors, lift = 4f * motion)
        drawMusicNotes()
    }
}

private val back = Path().apply {
    moveTo(25f, 99f)
    lineTo(25f, 32f)
    quadraticTo(25f, 18f, 39f, 18f)
    lineTo(66f, 18f)
    cubicTo(76f, 18f, 78f, 30f, 88f, 30f)
    lineTo(141f, 30f)
    quadraticTo(155f, 30f, 155f, 44f)
    lineTo(155f, 99f)
    close()
}

private val pocket = Path().apply {
    moveTo(32f, 46f)
    lineTo(148f, 46f)
    quadraticTo(163f, 46f, 161f, 61f)
    lineTo(154f, 104f)
    quadraticTo(152f, 117f, 139f, 117f)
    lineTo(41f, 117f)
    quadraticTo(28f, 117f, 26f, 104f)
    lineTo(19f, 61f)
    quadraticTo(17f, 46f, 32f, 46f)
    close()
}

internal fun DrawScope.drawMusicFolder(colors: IllustrationPalette, lift: Float = 0f) {
    drawPath(back, colors.shade)
    // 两张错开的专辑封套从文件夹中露出，封面仅为图形，不访问媒体文件。
    rotate(-9f, pivot = Offset(69f, 54f)) {
        drawRoundRect(colors.warm, Offset(38f, 27f), Size(66f, 66f), CornerRadius(9f))
        drawCircle(Color.White, 5f, Offset(51f, 39f), alpha = 0.76f)
    }
    translate(top = -lift) {
        rotate(9f, pivot = Offset(103f, 52f)) {
            drawRoundRect(colors.fresh, Offset(69f, 10f), Size(73f, 73f), CornerRadius(10f))
            drawCircle(Color.White, 19f, Offset(118f, 36f), alpha = 0.27f)
            drawCircle(Color.White, 8f, Offset(118f, 36f), alpha = 0.6f)
        }
    }
    translate(top = 3f) { drawPath(pocket, colors.shadow) }
    drawPath(pocket, colors.pocket)
}

internal inline fun DrawScope.clipFolderPocket(block: DrawScope.() -> Unit) {
    clipPath(pocket, block = block)
}
