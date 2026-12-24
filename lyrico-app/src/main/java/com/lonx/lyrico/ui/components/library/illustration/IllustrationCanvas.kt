package com.lonx.lyrico.ui.components.library.illustration

import android.graphics.Color as AndroidColor
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.lonx.lyrico.ui.components.library.libraryItemPalette
import com.lonx.lyrico.ui.theme.isDarkTheme

/** 插画统一使用 180 × 126 的绘图坐标，窄容器中等比居中。 */
@Composable
internal fun IllustrationCanvas(
    modifier: Modifier,
    draw: DrawScope.(IllustrationPalette) -> Unit,
) {
    val accent = libraryItemPalette().accent
    val dark = isDarkTheme
    val palette = remember(accent, dark) { IllustrationPalette(accent, dark) }
    Canvas(modifier) {
        val factor = minOf(size.width / 180f, size.height / 126f)
        translate(center.x - 90f * factor, center.y - 63f * factor) {
            scale(factor, pivot = Offset.Zero) { draw(palette) }
        }
    }
}

/** 带可见性与前台生命周期感知的插画画布，仅在可见且前台时推进动画相位。 */
@Composable
internal fun AnimatedIllustrationCanvas(
    compact: Boolean,
    durationMillis: Int = 4000,
    draw: DrawScope.(IllustrationPalette, phase: Float) -> Unit,
) {
    // Pager 预加载的相邻页与可见页共用生命周期，等插画进入窗口再开启动画。
    var visible by remember { mutableStateOf(false) }
    val phase = if (visible) rememberIllustrationPhase(durationMillis) else null
    val ratio = if (compact) 0.52f else 1f
    val modifier = Modifier
        .size((180 * ratio).dp, (126 * ratio).dp)
        .onVisibilityChanged(minFractionVisible = 0f) { visible = it }
    IllustrationCanvas(modifier) { colors ->
        draw(colors, phase?.value ?: 0f)
    }
}

internal class IllustrationPalette(accent: Color, dark: Boolean) {
    // 无彩色主题使用默认蓝，其他主题沿用强调色的色相。
    private val hsv = FloatArray(3).also { AndroidColor.colorToHSV(accent.toArgb(), it) }
    private val hue = if (hsv[1] < 0.08f) 217f else hsv[0]
    private val saturation = hsv[1].coerceIn(0.57f, 0.75f)
    // 黄绿等高亮色相需要更深的底色，避免白色图案融入背景。
    private val brightness = 1f - (Color.hsv(hue, saturation, 1f).luminance() - 0.34f).coerceIn(0f, 0.4f) * 0.5f
    private val base = Color.hsv(hue, saturation, brightness)
    private val light = Color.hsv((hue + 343f) % 360f, saturation * 0.58f, 1f)
    val shade = Color.hsv((hue + 10f) % 360f, saturation + 0.06f, brightness - 0.04f)
    val ink = lerp(Color(0xFF171E38), base, 0.12f)
    val shadow = if (dark) Color.Black.copy(alpha = 0.26f) else shade.copy(alpha = 0.13f)
    val line = lerp(base, Color.White, 0.52f)
    val primary = glaze(light, base, shade)
    val pocket = glaze(light, base, shade, 45f)
    val mint = glaze(Color(0xFF9FF4E3), Color(0xFF47DEC6), Color(0xFF20BEBB))
    val honey = glaze(Color(0xFFFFE89A), Color(0xFFFFBE58), Color(0xFFFF8954))
    val paper = glaze(
        lerp(light, Color.White, 0.86f), lerp(light, Color.White, 0.78f), lerp(light, Color.White, 0.54f),
    )
    val sky = glaze(Color(0xFFBEF6FF), Color(0xFF70D8FF), light)
    val ground = Brush.radialGradient(
        colors = listOf(shadow, shadow.copy(alpha = shadow.alpha * 0.48f), Color.Transparent),
        center = Offset.Zero,
        radius = 1f,
    )
}

private fun glaze(top: Color, middle: Color, bottom: Color, startY: Float = 15f): Brush =
    Brush.linearGradient(listOf(top, middle, bottom), Offset(70f, startY), Offset(103f, 112f))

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
