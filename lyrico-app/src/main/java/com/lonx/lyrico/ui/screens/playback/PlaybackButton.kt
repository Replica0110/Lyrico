package com.lonx.lyrico.ui.screens.playback

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs

// Lucide 仅提供描边图标；主播放键使用实心圆角轮廓以保证控制中心视觉重心。
private val FilledPlay: ImageVector by lazy {
    filledIcon(
        "playback-play",
        "M8 5.14v13.72a1 1 0 0 0 1.5.86l11-6.86a1 1 0 0 0 0-1.72l-11-6.86a1 1 0 0 0-1.5.86z",
    )
}

private val FilledPause: ImageVector by lazy {
    filledIcon(
        "playback-pause",
        "M7 5h2a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1H7a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1z",
        "M15 5h2a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1h-2a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1z",
    )
}

private fun filledIcon(name: String, vararg paths: String): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        paths.forEach { data ->
            addPath(
                pathData = PathParser().parsePathString(data).toNodes(),
                fill = SolidColor(Color.Black),
            )
        }
    }.build()

@Composable
internal fun PlaybackButton(
    playing: Boolean,
    label: String,
    tint: Color,
    compact: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduceMotion = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor == 0f
    val target = if (playing) 1f else 0f
    val phase = if (reduceMotion) rememberUpdatedState(target) else animateFloatAsState(
        target, tween(192, easing = LinearEasing), label = "PlaybackGlyph",
    )
    val pressScale = if (reduceMotion) rememberUpdatedState(1f) else animateFloatAsState(
        if (pressed) 0.92f else 1f,
        tween(if (pressed) 85 else 150, easing = LinearOutSlowInEasing),
        label = "PlaybackPress",
    )
    val play = rememberVectorPainter(FilledPlay)
    val pause = rememberVectorPainter(FilledPause)
    val glyphTint = if (tint.luminance() > 0.5f) Color(0xFF141414) else Color.White
    val colorFilter = remember(glyphTint) { ColorFilter.tint(glyphTint) }
    val circleSize = if (compact) 40.dp else 56.dp
    val iconSize = if (compact) 20.dp else 26.dp
    Canvas(
        modifier.size(if (compact) 48.dp else 72.dp)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
    ) {
        val progress = phase.value
        val distance = abs(2f * progress - 1f)
        val visibility = distance * distance * (3f - 2f * distance)
        val scale = (0.86f + 0.14f * visibility)
        val radius = minOf(size.minDimension, circleSize.toPx()) / 2f
        val edge = minOf(size.minDimension, iconSize.toPx())
        val glyph = if (progress < 0.5f) play else pause
        withTransform({
            scale(pressScale.value, pressScale.value, center)
        }) {
            drawCircle(color = tint, radius = radius, center = center)
            withTransform({
                scale(scale, scale, center)
                translate(center.x - edge / 2f, center.y - edge / 2f)
            }) {
                with(glyph) {
                    draw(Size(edge, edge), alpha = 0.34f + 0.66f * visibility, colorFilter = colorFilter)
                }
            }
        }
    }
}
