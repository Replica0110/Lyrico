package com.lonx.lyrico.ui.components.card

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.ui.components.effect.LocalMiuixPageBackdrop
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.material.GlassMaterials
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.edgeStroke
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 分组只采样页面底色。包含卡片本身的页面内容留给顶栏和浮层采样。 */
@Composable
internal fun MiuixPageCard(
    modifier: Modifier = Modifier,
    color: Color = MiuixTheme.colorScheme.surfaceContainer,
    content: @Composable ColumnScope.() -> Unit,
) {
    val backdrop = LocalMiuixPageBackdrop.current
    Card(
        modifier = if (backdrop != null) modifier.miuixPageCardGlass(backdrop, CardDefaults.CornerRadius) else modifier,
        colors = CardDefaults.defaultColors(color = if (backdrop != null) Color.Transparent else color),
        content = content,
    )
}

@Composable
internal fun Modifier.miuixPageCardGlass(backdrop: Backdrop, cornerRadius: Dp): Modifier {
    val dark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    return glassPanel(
        backdrop = backdrop,
        shape = GlassShape(cornerRadius),
        style = GlassDefaults.style(dark),
        // 页面源恒为主题纯色，保留材质的混色和光照边缘即可。
        material = GlassMaterials.puredThinGlass(dark).copy(blurRadius = 0.dp),
        stroke = GlassEdgeStrokes.forTheme(dark),
        shadow = null,
        shading = false,
    )
}

/** 列表项和可展开的歌词字段只绘制材质边缘及透底填充，避免逐行分配模糊层。 */
@Composable
internal fun MiuixListCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = CardDefaults.CornerRadius,
    insideMargin: PaddingValues = CardDefaults.InsideMargin,
    color: Color = MiuixTheme.colorScheme.surfaceContainer,
    showIndication: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val surface = modifier.miuixListCardEdge(cornerRadius)
    val colors = CardDefaults.defaultColors(color = miuixListCardColor(color))
    if (onClick == null && !showIndication) {
        Card(modifier = surface, cornerRadius = cornerRadius, insideMargin = insideMargin, colors = colors, content = content)
    } else {
        Card(
            modifier = surface,
            cornerRadius = cornerRadius,
            insideMargin = insideMargin,
            colors = colors,
            showIndication = showIndication,
            onClick = onClick,
            content = content,
        )
    }
}

@Composable
internal fun Modifier.miuixListCardEdge(cornerRadius: Dp): Modifier {
    if (LocalMiuixPageBackdrop.current == null) return this
    val dark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    return edgeStroke(GlassShape(cornerRadius), GlassEdgeStrokes.forTheme(dark))
}

@Composable
internal fun miuixListCardColor(color: Color = MiuixTheme.colorScheme.surfaceContainer): Color {
    if (LocalMiuixPageBackdrop.current == null) return color
    val scheme = MiuixTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    return if (dark) scheme.onSurfaceContainer.copy(alpha = 0.1f) else scheme.surfaceContainer.copy(alpha = 0.72f)
}
