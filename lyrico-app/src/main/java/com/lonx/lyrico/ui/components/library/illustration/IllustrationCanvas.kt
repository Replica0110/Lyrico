package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.lonx.lyrico.ui.components.library.libraryItemPalette
import com.lonx.lyrico.ui.theme.LyricoColors

/** 扫描与空状态统一使用 180 × 126 的绘图坐标，窄容器中等比居中。 */
@Composable
internal fun IllustrationCanvas(
    modifier: Modifier,
    draw: DrawScope.(IllustrationPalette) -> Unit,
) {
    val accent = libraryItemPalette().accent
    val warm = LyricoColors.emptyIllustrationWarm
    val fresh = LyricoColors.emptyIllustrationFresh
    val palette = remember(accent, warm, fresh) { IllustrationPalette(accent, warm, fresh) }
    Canvas(modifier) {
        val factor = minOf(size.width / 180f, size.height / 126f)
        translate(center.x - 90f * factor, center.y - 63f * factor) {
            scale(factor, pivot = Offset.Zero) { draw(palette) }
        }
    }
}

internal class IllustrationPalette(val accent: Color, val warm: Color, val fresh: Color) {
    val shade = lerp(accent, Color.Black, 0.23f)
    val shadow = accent.copy(alpha = 0.14f)
    // 深色模式的浅色动态主色需要留出白色符号的对比度。
    private val base = lerp(accent, Color.Black, ((accent.luminance() - 0.32f) * 0.55f).coerceIn(0f, 0.26f))
    private val gradient = listOf(lerp(base, Color.White, 0.37f), base, lerp(base, Color.Black, 0.1f))
    val front = Brush.linearGradient(gradient, Offset(60f, 15f), Offset(85f, 119f))
    val pocket = Brush.linearGradient(gradient, Offset(60f, 46f), Offset(85f, 123f))
}

/** 只在绘制时读取帧进度，预览和非前台页面绘制静态图。 */
@Composable
internal fun rememberIllustrationPhase(durationMillis: Int): State<Float>? {
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    if (!lifecycle.isAtLeast(Lifecycle.State.RESUMED) || LocalInspectionMode.current) return null
    return rememberInfiniteTransition(label = "illustration").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis, easing = LinearEasing)),
        label = "phase",
    )
}
