@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.fab

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.material.GlassEffect
import com.moriafly.salt.ui.material.glass
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.glass.GlassFloatingActionButton
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.GlassTransformPopup
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.moriafly.salt.ui.Icon as SaltIcon

enum class ExpandableFabMenuPosition {
    BottomEnd,
    BottomStart,
    TopEnd,
    TopStart,
    CenterStart,
    CenterEnd
}

@Composable
fun BoxScope.ExpandableFabMenu(
    visible: Boolean,
    expanded: Boolean,
    enabled: Boolean,
    itemCount: Int,
    modifier: Modifier = Modifier,
    style: ExpandableFabMenuStyle = ExpandableFabMenuStyle.default(),
    position: ExpandableFabMenuPosition = ExpandableFabMenuPosition.BottomEnd,
    openUpward: Boolean = false,
    onExpandedChange: (Boolean) -> Unit,
    menuContent: @Composable ColumnScope.() -> Unit
) {
    val effectiveExpanded = visible && expanded && enabled

    val baseModifier = modifier
        .align(position.alignment)
        .then(position.windowInsets?.let { Modifier.windowInsetsPadding(it) } ?: Modifier)
        .padding(position.edgePadding)
    val backdrop = LocalGlassFabSurfaceMiuix.current
    if (LocalUiEngine.current == UiEngine.MIUIX && backdrop != null) {
        val anchor = rememberGlassPopupAnchor()
        var anchorBottom by remember { mutableFloatStateOf(Float.NaN) }
        var hostTop by remember { mutableFloatStateOf(0f) }
        val haptic = LocalHapticFeedback.current
        AnimatedVisibility(
            visible = visible,
            modifier = baseModifier,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f),
        ) {
            GlassFloatingActionButton(
                onClick = {
                    if (enabled && !effectiveExpanded) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onExpandedChange(true)
                    }
                },
                modifier = Modifier.glassPopupAnchor(anchor, style.mainFabSize / 2, floating = true)
                    .then(if (openUpward) Modifier.onGloballyPositioned { anchorBottom = it.positionInWindow().y + it.size.height } else Modifier)
                    .semantics { if (!enabled) disabled() },
                backdrop = backdrop,
                size = style.mainFabSize,
            ) {
                Box(Modifier.glassPopupAnchorContent(anchor)) { CollapsedFabIcon(style) }
            }
        }
        val popup: @Composable BoxScope.() -> Unit = {
            GlassTransformPopup(
                show = effectiveExpanded,
                onDismissRequest = { onExpandedChange(false) },
                anchor = anchor,
                backdrop = backdrop,
                anchorContent = { CollapsedFabIcon(style) },
                horizontalAlignment = position.horizontalContentAlignment,
                content = menuContent,
            )
        }
        if (openUpward) {
            if (effectiveExpanded) {
                Box(
                    Modifier.matchParentSize().clickable(interactionSource = null, indication = null) {
                        onExpandedChange(false)
                    },
                )
            }
            // Leave RC06's edge margin after the anchor bottom. This rules out opening below
            // while preserving RC06's native bottom-to-bottom alignment.
            Box(
                Modifier.matchParentSize()
                    .onGloballyPositioned { hostTop = it.positionInWindow().y }
                    .layout { measurable, constraints ->
                        val height = if (anchorBottom.isFinite()) {
                            (anchorBottom - hostTop + GlassPopupDefaults.SafeMargin.toPx()).roundToInt().coerceIn(0, constraints.maxHeight)
                        } else constraints.maxHeight
                        val panel = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                        layout(constraints.maxWidth, constraints.maxHeight) { panel.place(0, 0) }
                    },
                content = popup,
            )
        } else {
            popup()
        }
        return
    }

    BackHandler(enabled = effectiveExpanded) {
        onExpandedChange(false)
    }

    AnimatedVisibility(
        visible = effectiveExpanded,
        enter = fadeIn(animationSpec = tween(200)),
        exit = fadeOut(animationSpec = tween(150)),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(style.scrimColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    onExpandedChange(false)
                }
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(180)) + scaleIn(
            initialScale = 0.85f,
            transformOrigin = position.transformOrigin,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 500f)
        ),
        exit = fadeOut(animationSpec = tween(140)) + scaleOut(
            targetScale = 0.85f,
            transformOrigin = position.transformOrigin
        ),
        modifier = baseModifier
    ) {
        MorphExpandableFabMenu(
            expanded = effectiveExpanded,
            enabled = enabled,
            position = position,
            style = style,
            onExpandedChange = onExpandedChange,
            menuContent = menuContent,
            itemCount = itemCount
        )
    }
}

@Composable
private fun MorphExpandableFabMenu(
    expanded: Boolean,
    enabled: Boolean,
    position: ExpandableFabMenuPosition,
    itemCount: Int,
    style: ExpandableFabMenuStyle,
    onExpandedChange: (Boolean) -> Unit,
    menuContent: @Composable ColumnScope.() -> Unit
) {
    val expandedHeight = style.expandedHeightFor(itemCount)
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !expanded && enabled) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 800f),
        label = "fabPressScale"
    )

    val transition = updateTransition(
        targetState = expanded,
        label = "expandableFabMenuTransition"
    )
    val morphSpring = spring<Dp>(dampingRatio = 0.76f, stiffness = 460f)

    val width by transition.animateDp(
        transitionSpec = { morphSpring },
        label = "fabMenuWidth"
    ) { isExpanded ->
        if (isExpanded) style.expandedWidth else style.mainFabSize
    }

    val height by transition.animateDp(
        transitionSpec = { morphSpring },
        label = "fabMenuHeight"
    ) { isExpanded ->
        if (isExpanded) expandedHeight else style.mainFabSize
    }

    val cornerRadius by transition.animateDp(
        transitionSpec = { morphSpring },
        label = "fabMenuCornerRadius"
    ) { isExpanded ->
        if (isExpanded) style.cornerRadius else style.collapsedCornerRadius
    }

    val shadowElevation by transition.animateDp(
        transitionSpec = { morphSpring },
        label = "fabMenuShadowElevation"
    ) { isExpanded ->
        if (isExpanded) 14.dp else 8.dp
    }

    val containerColor by transition.animateColor(
        transitionSpec = { spring(stiffness = 460f) },
        label = "fabMenuContainerColor"
    ) { isExpanded ->
        if (isExpanded) style.expandedContainerColor else style.mainContainerColor
    }

    val isDark = if (LocalUiEngine.current == UiEngine.SALT) {
        SaltTheme.colors.background.luminance() < 0.5f
    } else {
        MiuixTheme.colorScheme.background.luminance() < 0.5f
    }
    val shape = RoundedCornerShape(cornerRadius)
    val edgeStrokeBrush = remember(isDark, expanded) {
        val topAlpha = when {
            expanded && !isDark -> 0.72f
            expanded && isDark -> 0.30f
            !expanded && !isDark -> 0.45f
            else -> 0.24f
        }
        val midAlpha = if (isDark) 0.08f else 0.20f
        val bottomColor = if (isDark) Color.White.copy(alpha = 0.03f) else Color.Black.copy(alpha = 0.08f)
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = topAlpha),
                Color.White.copy(alpha = midAlpha),
                bottomColor
            )
        )
    }

    val saltGlassSurface = if (LocalUiEngine.current == UiEngine.SALT) {
        LocalGlassFabSurfaceSalt.current
    } else {
        null
    }

    val fallbackSurfaceModifier = Modifier
        .shadow(
            elevation = shadowElevation,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.22f),
            spotColor = Color.Black.copy(alpha = 0.28f)
        )
        .clip(shape)
        .background(containerColor)
        .border(width = 1.dp, brush = edgeStrokeBrush, shape = shape)

    val usesRealSaltGlass = expanded && saltGlassSurface != null && saltGlassSurface.effect !is GlassEffect.Solid

    val containerModifier = when {
        usesRealSaltGlass -> {
            Modifier
                .shadow(
                    elevation = shadowElevation,
                    shape = shape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.18f),
                    spotColor = Color.Black.copy(alpha = 0.22f)
                )
                .glass(
                    source = saltGlassSurface.source,
                    shape = shape,
                    effect = saltGlassSurface.effect,
                )
                .background(SaltTheme.colors.popup.copy(alpha = 0.68f), shape)
                .border(width = 1.dp, color = SaltTheme.colors.stroke, shape = shape)
        }
        else -> fallbackSurfaceModifier
    }

    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .width(width)
            .height(height)
            .then(containerModifier)
            .clickable(
                enabled = enabled && !expanded,
                interactionSource = interactionSource,
                indication = null
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onExpandedChange(true)
            },
        contentAlignment = position.contentAlignment
    ) {
        if (expanded && !usesRealSaltGlass) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = if (isDark) 0.06f else 0.24f),
                            0.35f to Color.Transparent
                        )
                    )
            )
        }

        AnimatedVisibility(
            visible = !expanded,
            modifier = Modifier.align(Alignment.Center),
            enter = fadeIn(animationSpec = tween(durationMillis = 150, delayMillis = 60)) + scaleIn(
                initialScale = 0.72f,
                animationSpec = spring(dampingRatio = 0.75f, stiffness = 500f)
            ),
            exit = fadeOut(animationSpec = tween(durationMillis = 90)) + scaleOut(
                targetScale = 0.72f,
                animationSpec = tween(durationMillis = 90)
            )
        ) {
            Box(
                modifier = Modifier.size(style.mainFabSize),
                contentAlignment = Alignment.Center
            ) {
                CollapsedFabIcon(style = style)
            }
        }

        AnimatedVisibility(
            visible = expanded,
            modifier = Modifier.align(position.contentAlignment),
            enter = fadeIn(animationSpec = tween(durationMillis = 180, delayMillis = 40)) + scaleIn(
                initialScale = 0.88f,
                transformOrigin = position.transformOrigin,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 480f)
            ),
            exit = fadeOut(animationSpec = tween(durationMillis = 100)) + scaleOut(
                targetScale = 0.9f,
                transformOrigin = position.transformOrigin,
                animationSpec = tween(durationMillis = 100)
            )
        ) {
            val scrollState = rememberScrollState()
            val scrollable by remember { derivedStateOf { scrollState.maxValue > 0 } }
            Column(
                modifier = Modifier
                    .width(style.expandedWidth)
                    .height(expandedHeight)
                    .padding(style.contentPadding)
                    .verticalScroll(scrollState, enabled = expanded && scrollable),
                verticalArrangement = Arrangement.spacedBy(0.dp),
                horizontalAlignment = position.horizontalContentAlignment,
                content = menuContent
            )
        }
    }
}

@Composable
private fun CollapsedFabIcon(
    style: ExpandableFabMenuStyle
) {
    if (LocalUiEngine.current == UiEngine.SALT) {
        SaltIcon(
            painter = rememberVectorPainter(style.mainIcon),
            contentDescription = "Actions",
            tint = style.mainContentColor,
            modifier = Modifier.size(style.mainIconSize),
        )
        return
    }
    Icon(
        imageVector = style.mainIcon,
        contentDescription = "Actions",
        tint = style.mainContentColor,
        modifier = Modifier
            .size(style.mainIconSize)
    )
}

private val ExpandableFabMenuPosition.alignment: Alignment
    get() = when (this) {
        ExpandableFabMenuPosition.BottomEnd -> Alignment.BottomEnd
        ExpandableFabMenuPosition.BottomStart -> Alignment.BottomStart
        ExpandableFabMenuPosition.TopEnd -> Alignment.TopEnd
        ExpandableFabMenuPosition.TopStart -> Alignment.TopStart
        ExpandableFabMenuPosition.CenterStart -> Alignment.CenterStart
        ExpandableFabMenuPosition.CenterEnd -> Alignment.CenterEnd
    }

internal val ExpandableFabMenuPosition.edgePadding: PaddingValues
    get() = when (this) {
        ExpandableFabMenuPosition.BottomEnd,
        ExpandableFabMenuPosition.CenterEnd -> PaddingValues(
            end = 16.dp,
            bottom = if (this == ExpandableFabMenuPosition.BottomEnd) 24.dp else 0.dp
        )

        ExpandableFabMenuPosition.BottomStart,
        ExpandableFabMenuPosition.CenterStart -> PaddingValues(
            start = 16.dp,
            bottom = if (this == ExpandableFabMenuPosition.BottomStart) 24.dp else 0.dp
        )

        ExpandableFabMenuPosition.TopEnd -> PaddingValues(
            top = 24.dp,
            end = 16.dp
        )

        ExpandableFabMenuPosition.TopStart -> PaddingValues(
            top = 24.dp,
            start = 16.dp
        )
    }

private val ExpandableFabMenuPosition.windowInsets: WindowInsets?
    @Composable
    get() = when (this) {
        ExpandableFabMenuPosition.TopStart,
        ExpandableFabMenuPosition.TopEnd -> WindowInsets.statusBars

        ExpandableFabMenuPosition.BottomStart,
        ExpandableFabMenuPosition.BottomEnd -> WindowInsets.navigationBars

        ExpandableFabMenuPosition.CenterStart,
        ExpandableFabMenuPosition.CenterEnd -> null
    }
private val ExpandableFabMenuPosition.contentAlignment: Alignment
    get() = when (this) {
        ExpandableFabMenuPosition.BottomEnd -> Alignment.BottomEnd
        ExpandableFabMenuPosition.BottomStart -> Alignment.BottomStart
        ExpandableFabMenuPosition.TopEnd -> Alignment.TopEnd
        ExpandableFabMenuPosition.TopStart -> Alignment.TopStart
        ExpandableFabMenuPosition.CenterStart -> Alignment.CenterStart
        ExpandableFabMenuPosition.CenterEnd -> Alignment.CenterEnd
    }

private val ExpandableFabMenuPosition.horizontalContentAlignment: Alignment.Horizontal
    get() = when (this) {
        ExpandableFabMenuPosition.BottomEnd,
        ExpandableFabMenuPosition.TopEnd,
        ExpandableFabMenuPosition.CenterEnd -> Alignment.End

        ExpandableFabMenuPosition.BottomStart,
        ExpandableFabMenuPosition.TopStart,
        ExpandableFabMenuPosition.CenterStart -> Alignment.Start
    }

@Composable
fun ExpandableFabMenuStyle.expandedHeightFor(itemCount: Int): Dp = with(LocalDensity.current) {
    // 与 Column 逐项测量时的取整方式一致，避免短菜单出现几像素的滚动范围。
    val itemsHeight = itemHeight.roundToPx() * itemCount.coerceAtLeast(1)
    val padding = contentPadding.calculateTopPadding().roundToPx() +
        contentPadding.calculateBottomPadding().roundToPx()
    (itemsHeight + padding).toDp().coerceIn(minExpandedHeight, maxExpandedHeight)
}

private val ExpandableFabMenuPosition.transformOrigin: TransformOrigin
    get() = when (this) {
        ExpandableFabMenuPosition.BottomEnd -> TransformOrigin(1f, 1f)
        ExpandableFabMenuPosition.BottomStart -> TransformOrigin(0f, 1f)
        ExpandableFabMenuPosition.TopEnd -> TransformOrigin(1f, 0f)
        ExpandableFabMenuPosition.TopStart -> TransformOrigin(0f, 0f)
        ExpandableFabMenuPosition.CenterStart -> TransformOrigin(0f, 0.5f)
        ExpandableFabMenuPosition.CenterEnd -> TransformOrigin(1f, 0.5f)
    }
