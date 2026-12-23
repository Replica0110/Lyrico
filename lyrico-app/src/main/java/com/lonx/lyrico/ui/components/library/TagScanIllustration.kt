package com.lonx.lyrico.ui.components.library

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.lonx.lyrico.ui.theme.LyricoColors

@Composable
internal fun TagScanIllustration(scanning: Boolean, compact: Boolean) {
    val accent = libraryItemPalette().accent
    val warm = LyricoColors.emptyIllustrationWarm
    val fresh = LyricoColors.emptyIllustrationFresh
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val sweep = if (scanning && lifecycle.isAtLeast(Lifecycle.State.RESUMED) && !LocalInspectionMode.current) {
        rememberInfiniteTransition(label = "tagScan").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing)),
            label = "scanLine",
        )
    } else null

    val width = if (compact) 120.dp else 180.dp
    Spacer(
        Modifier.size(width, width * 0.7f).drawWithCache {
            val back = Path().apply {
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
            val pocket = Path().apply {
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
            val notes = Path().apply {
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
            val front = Brush.linearGradient(
                colors = listOf(lerp(accent, Color.White, 0.37f), accent, lerp(accent, Color.Black, 0.1f)),
                start = Offset(60f, 46f),
                end = Offset(85f, 123f),
            )
            val beam = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0f), Color.White.copy(alpha = 0.36f)),
                startY = -22f,
                endY = 0f,
            )
            val shade = lerp(accent, Color.Black, 0.23f)
            val factor = minOf(size.width / 180f, size.height / 126f)
            onDrawBehind {
                // 扫描线只表示正在读取。真实的文件进度由下方进度条呈现。
                val phase = sweep?.value ?: if (scanning) 0.55f else 1f
                val y = 22f + 93f * (phase / 0.84f).coerceAtMost(1f)
                val opacity = (minOf(phase, 0.9f - phase) * 12f).coerceIn(0f, 1f)
                val reveal = if (scanning) ((1f - phase) * 8f).coerceAtMost(1f) else 1f
                scale(factor, pivot = Offset.Zero) {
                    drawPath(back, shade)
                    // 两张错开的专辑封套从文件夹中露出，封面仅为图形，不访问媒体文件。
                    rotate(-9f, pivot = Offset(69f, 54f)) {
                        drawRoundRect(warm, Offset(38f, 27f), Size(66f, 66f), CornerRadius(9f))
                        drawCircle(Color.White.copy(alpha = 0.76f), 5f, Offset(51f, 39f))
                    }
                    rotate(9f, pivot = Offset(103f, 52f)) {
                        drawRoundRect(fresh, Offset(69f, 10f), Size(73f, 73f), CornerRadius(10f))
                        drawCircle(Color.White.copy(alpha = 0.27f), 19f, Offset(118f, 36f))
                        drawCircle(Color.White.copy(alpha = 0.6f), 8f, Offset(118f, 36f))
                    }
                    translate(top = 3f) { drawPath(pocket, accent.copy(alpha = 0.14f)) }
                    drawPath(pocket, front)
                    drawPath(notes, Color.White.copy(alpha = 0.66f))
                    clipRect(right = 180f, bottom = y) {
                        drawPath(notes, Color.White.copy(alpha = reveal))
                    }
                    if (opacity > 0f) {
                        translate(top = y) {
                            drawLine(accent, Offset(5f, 0f), Offset(175f, 0f), 3f, StrokeCap.Round, alpha = opacity)
                        }
                        clipPath(pocket) {
                            translate(top = y) {
                                drawRect(beam, Offset(0f, -22f), Size(180f, 22f), alpha = opacity)
                                drawLine(Color.White, Offset.Zero, Offset(180f, 0f), 2f, alpha = opacity)
                            }
                        }
                    }
                }
            }
        }
    )
}
