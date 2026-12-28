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
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.ui.components.icons.LucideIcons
import kotlin.math.abs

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
        if (pressed) 0.93f else 1f,
        tween(if (pressed) 85 else 150, easing = LinearOutSlowInEasing),
        label = "PlaybackPress",
    )
    val play = rememberVectorPainter(LucideIcons.Play)
    val pause = rememberVectorPainter(LucideIcons.Pause)
    val colorFilter = remember(tint) { ColorFilter.tint(tint) }
    val iconSize = if (compact) 32.dp else 34.dp
    Canvas(
        modifier.size(if (compact) 48.dp else 72.dp)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
    ) {
        // 在淡出最低点交换完整轮廓，每帧只画一个图标。反向点击时沿原进度返回。
        val progress = phase.value
        val distance = abs(2f * progress - 1f)
        val visibility = distance * distance * (3f - 2f * distance)
        val scale = (0.86f + 0.14f * visibility) * pressScale.value
        val edge = minOf(size.minDimension, iconSize.toPx())
        val glyph = if (progress < 0.5f) play else pause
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
