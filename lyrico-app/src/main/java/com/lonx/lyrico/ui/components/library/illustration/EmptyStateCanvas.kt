package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos

@Composable
internal fun EmptyStateCanvas(
    compact: Boolean,
    draw: DrawScope.(IllustrationPalette, Float) -> Unit,
) {
    // Pager 预加载的相邻页与可见页共用生命周期，等插画进入窗口再开启动画。
    var visible by remember { mutableStateOf(false) }
    val phase = if (visible) rememberIllustrationPhase(4000) else null
    val preview = LocalInspectionMode.current
    val entrance = remember(preview) { Animatable(if (preview) 1f else 0.9f) }
    if (phase != null) {
        LaunchedEffect(entrance) {
            if (entrance.value < 1f) entrance.animateTo(1f, tween(420))
        }
    }
    val ratio = if (compact) 0.45f else 1f
    val modifier = Modifier
        .size((188 * ratio).dp, (152 * ratio).dp)
        .onVisibilityChanged(minFractionVisible = 0f) { visible = it }
    IllustrationCanvas(modifier) { colors ->
        val motion = 0.5f - 0.5f * cos((phase?.value ?: 0f) * 2 * PI).toFloat()
        scale(entrance.value, pivot = Offset(90f, 63f)) {
            draw(colors, motion)
        }
    }
}
