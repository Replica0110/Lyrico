// Copyright 2026, compose-miuix-ui contributors
// SPDX-License-Identifier: Apache-2.0
// Adapted from v0.9.5-rc06 GlassTabRow.kt for source icons and pager-driven selection.

package com.lonx.lyrico.ui.components.tabs

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import com.lonx.lyrico.data.song.search.SearchSourceTabStyle
import com.lonx.lyrico.ui.components.effect.searchHeaderMaterial
import kotlin.math.abs
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassMotion
import top.yukonga.miuix.kmp.glass.GlassScrollableTabRow
import top.yukonga.miuix.kmp.glass.GlassTabRowDefaults
import top.yukonga.miuix.kmp.glass.glass
import top.yukonga.miuix.kmp.glass.glassShadow
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.ShaderBrushCache
import top.yukonga.miuix.kmp.material.drawGlassEdge
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication

@Composable
internal fun GlassSourceTabs(
    tabs: List<SourcePillTab>,
    selectedIndex: Int,
    tabStyle: SearchSourceTabStyle,
    onSelect: (Int) -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    backdrop: Backdrop,
    raised: Boolean,
) {
    if (tabs.isEmpty()) return
    val surfaceAlpha = if (raised) 1f else 0f
    val padding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val labels = tabs.map { it.label }
        val textOnly = tabStyle == SearchSourceTabStyle.TEXT_ONLY || tabs.all { it.imageVector == null && it.iconPath == null }
        // Native RC06 has no scroll-to-selection API. Use the extended row only when needed.
        if (enabled && textOnly && labels.distinct().size == labels.size && labelsFit(labels, maxWidth)) {
            GlassScrollableTabRow(
                tabs = labels,
                selectedIndex = selectedIndex,
                onSelect = onSelect,
                backdrop = backdrop,
                contentPadding = padding,
                surfaceAlpha = surfaceAlpha,
            )
        } else {
            ExtendedSourceTabs(tabs, selectedIndex, onSelect, tabStyle, enabled, backdrop, padding, surfaceAlpha)
        }
    }
}

@Composable
private fun labelsFit(labels: List<String>, width: Dp): Boolean {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val subtitle = MiuixTheme.textStyles.subtitle
    val body = MiuixTheme.textStyles.body2
    return remember(labels, width, measurer, density, subtitle, body) {
        with(density) {
            val minimum = GlassTabRowDefaults.MinTabWidth.roundToPx()
            val gap = GlassTabRowDefaults.TabGap.roundToPx()
            val padding = GlassTabRowDefaults.TabPaddingHorizontal.roundToPx() * 2
            var space = width.roundToPx() - 12.dp.roundToPx() * 2 - gap * (labels.size - 1)
            labels.all { label ->
                val textWidth = maxOf(
                    measurer.measure(label, style = subtitle, maxLines = 1).size.width,
                    measurer.measure(label, style = body, maxLines = 1).size.width,
                )
                space -= maxOf(minimum, textWidth + padding)
                space >= 0
            }
        }
    }
}

@Composable
private fun ExtendedSourceTabs(
    tabs: List<SourcePillTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    tabStyle: SearchSourceTabStyle,
    enabled: Boolean,
    backdrop: Backdrop,
    contentPadding: PaddingValues,
    surfaceAlpha: Float,
) {
    val requests = remember(tabs.size) { List(tabs.size) { BringIntoViewRequester() } }
    val scroll = rememberScrollState()
    LaunchedEffect(selectedIndex, enabled, scroll.maxValue) {
        if (enabled && scroll.maxValue > 0) requests.getOrNull(selectedIndex)?.bringIntoView()
    }
    val height = GlassTabRowDefaults.Height
    val tabGap = GlassTabRowDefaults.TabGap
    val minTabWidth = GlassTabRowDefaults.MinTabWidth
    val colors = GlassTabRowDefaults.primaryColors()
    val shape = GlassTabRowDefaults.shape(height)
    val style = GlassDefaults.Style
    val stroke = GlassTabRowDefaults.stroke()
    val shadow = GlassShadows.Float
    val index = selectedIndex.coerceIn(0, tabs.lastIndex)
    val resolvedMaterial = searchHeaderMaterial(GlassTabRowDefaults.material())
    val rampState = animateFloatAsState(
        targetValue = surfaceAlpha,
        animationSpec = GlassTabMaterialTransitionSpec,
        label = "scrollableGlassTabRamp",
    )
    val showGlass by remember(backdrop) {
        derivedStateOf { rampState.value > 0.001f }
    }

    val horizontalShadowPadding = ((shadow.radius + abs(shadow.offsetX)) / GlassDefaults.SourceDensity).dp

    // Expand the scroll clip around the reported bounds so shadow padding doesn't inset the tabs.
    Box(
        modifier = Modifier.layout { measurable, constraints ->
            val horizontalPx = horizontalShadowPadding.roundToPx()
            val verticalPx = ScrollableGlassTabShadowPadding.roundToPx()
            val placeable = measurable.measure(
                constraints.copy(minHeight = 0).offset(horizontal = horizontalPx * 2, vertical = verticalPx * 2),
            )
            val layoutWidth = (placeable.width - horizontalPx * 2).coerceAtLeast(0)
            val layoutHeight = (placeable.height - verticalPx * 2).coerceAtLeast(0)
            layout(layoutWidth, layoutHeight) {
                placeable.placeRelative(-horizontalPx, -verticalPx)
            }
        },
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(scroll, enabled = enabled)
                .padding(horizontal = horizontalShadowPadding, vertical = ScrollableGlassTabShadowPadding)
                .padding(contentPadding)
                .height(height)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(tabGap),
        ) {
            tabs.forEachIndexed { position, tab ->
                key(position) {
                    val selected = position == index
                    val interactionSource = remember { MutableInteractionSource() }
                    val edgeBrushCache = remember { ShaderBrushCache() }
                    val target = animateColorAsState(
                        targetValue = if (selected) colors.selectedContainerColor else colors.containerColor,
                        animationSpec = GlassMotion.navContent(),
                        label = "scrollableGlassTabContainer",
                    )
                    val contentColorState = animateColorAsState(
                        targetValue = if (selected) colors.selectedContentColor else colors.contentColor,
                        animationSpec = GlassMotion.navContent(),
                        label = "scrollableGlassTabContent",
                    )
                    val contentColorProducer = remember { ColorProducer { contentColorState.value } }
                    val rim = animateFloatAsState(
                        targetValue = if (selected) 0f else colors.restingStrokeAlpha,
                        animationSpec = GlassMotion.navContentFloat(),
                        label = "scrollableGlassTabRim",
                    )

                    fun containerColor(): Color {
                        val settled = target.value
                        return if (selected) {
                            settled
                        } else {
                            lerp(
                                colors.restingContainerColor,
                                settled,
                                rampState.value,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(min = minTabWidth)
                            .bringIntoViewRequester(requests[position])
                            .glassShadow(shape, shadow, rampState.value)
                            .clip(shape)
                            .drawBehind {
                                if (!selected) {
                                    drawRect(colors.restingContainerColor)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (showGlass) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .graphicsLayer { alpha = rampState.value }
                                    .glass(
                                        backdrop = backdrop,
                                        shape = shape,
                                        style = style,
                                        material = resolvedMaterial,
                                        stroke = stroke,
                                        shading = false,
                                    ),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(min = minTabWidth)
                                .drawBehind {
                                    val settled = target.value
                                    val currentRamp = rampState.value
                                    if (selected) {
                                        drawRect(settled)
                                    } else if (settled.alpha > 0f) {
                                        val fillAlpha = if (settled != colors.containerColor) 1f else currentRamp
                                        if (fillAlpha > 0f) {
                                            drawRect(settled.copy(alpha = settled.alpha * fillAlpha))
                                        }
                                    }
                                }
                                .drawWithContent {
                                    drawContent()
                                    val currentRamp = rampState.value
                                    val restingRim = (1f - currentRamp) * rim.value
                                    if (restingRim > 0.001f) {
                                        drawGlassEdge(shape, stroke, style, containerColor(), restingRim, brushCache = edgeBrushCache)
                                    }
                                }
                                .selectable(
                                    enabled = enabled,
                                    selected = selected,
                                    onClick = { onSelect(position) },
                                    role = Role.Tab,
                                    interactionSource = interactionSource,
                                    indication = remember { MiuixIndication() },
                                )
                                .padding(
                                    horizontal = GlassTabRowDefaults.TabPaddingHorizontal,
                                    vertical = GlassTabRowDefaults.TabPaddingVertical,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            val icon = tabStyle != SearchSourceTabStyle.TEXT_ONLY &&
                                (tab.iconPath != null || tab.imageVector != null)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                if (icon) SourcePillTabIconMiuix(tab, contentColorState.value)
                                if (!icon || tabStyle != SearchSourceTabStyle.ICON_ONLY) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (!selected) {
                                            Text(
                                                tab.label,
                                                style = MiuixTheme.textStyles.subtitle,
                                                maxLines = 1,
                                                modifier = Modifier.clearAndSetSemantics {}.drawWithContent {},
                                            )
                                        }
                                        Text(
                                            text = tab.label,
                                            color = contentColorProducer,
                                            style = if (selected) MiuixTheme.textStyles.subtitle else MiuixTheme.textStyles.body2,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private val ScrollableGlassTabShadowPadding = 20.dp

private val GlassTabMaterialTransitionSpec = tween<Float>(450, easing = LinearEasing)
