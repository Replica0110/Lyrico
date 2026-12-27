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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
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
    val play = remember {
        Path().apply {
            moveTo(4.15f, 4.55f)
            quadraticTo(4.15f, -0.25f, 8.15f, 2.25f)
            lineTo(20.55f, 10f)
            quadraticTo(22.15f, 11f, 22.15f, 12f)
            quadraticTo(22.15f, 13f, 20.55f, 14f)
            lineTo(8.15f, 21.75f)
            quadraticTo(4.15f, 24.25f, 4.15f, 19.45f)
            close()
        }
    }
    val pause = remember {
        Path().apply {
            addRoundRect(RoundRect(3f, 1f, 8.5f, 23f, CornerRadius(1.8f)))
            addRoundRect(RoundRect(15.5f, 1f, 21f, 23f, CornerRadius(1.8f)))
        }
    }
    val iconSize = if (compact) 30.dp else 42.dp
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
        val unit = minOf(size.minDimension, iconSize.toPx()) * scale / 24f
        withTransform({
            translate(center.x - 12f * unit, center.y - 12f * unit)
            scale(unit, unit, Offset.Zero)
        }) {
            drawPath(if (progress < 0.5f) play else pause, tint, alpha = 0.34f + 0.66f * visibility)
        }
    }
}
