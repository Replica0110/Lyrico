package com.lonx.lyrico.ui.components.tabs

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.song.search.SearchSourceTabStyle
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.button.PillButtonSize
import com.lonx.lyrico.ui.components.effect.LocalFloatingSearchSurfaceMiuix
import com.lonx.lyrico.ui.components.effect.floatingSearchSurfaceMiuix
import com.lonx.lyrico.ui.components.plugin.PluginIcon
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.glass.GlassScrollableTabRow
import top.yukonga.miuix.kmp.glass.GlassTabRowDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val SourceTabHeight = GlassTabRowDefaults.NeutralHeight
private val SourceTabGap = 8.dp
private val SourceTabMinWidth = 64.dp

@Composable
internal fun SourcePillTabRowMiuix(
    tabs: List<SourcePillTab>,
    selectedTabIndex: Int,
    tabStyle: SearchSourceTabStyle,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val surface = LocalFloatingSearchSurfaceMiuix.current
    val backdrop = surface?.backdrop
    val textOnly = tabStyle == SearchSourceTabStyle.TEXT_ONLY ||
        tabs.all { it.imageVector == null && it.iconPath == null }
    if (backdrop != null && enabled && textOnly && tabs.isNotEmpty()) {
        BoxWithConstraints(modifier.fillMaxWidth()) {
            val labels = tabs.map { it.label }
            // GlassScrollableTabRow 用标签文本作 key，且不支持跟随分页滚动到选中项。
            if (labels.distinct().size == labels.size && labelsFit(labels, maxWidth)) {
                GlassScrollableTabRow(
                    tabs = labels,
                    selectedIndex = selectedTabIndex,
                    onSelect = onTabSelected,
                    backdrop = backdrop,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    height = SourceTabHeight,
                    tabGap = SourceTabGap,
                    minTabWidth = SourceTabMinWidth,
                    surfaceAlpha = if (surface.raised) 1f else 0f,
                )
            } else {
                SourcePillsMiuix(tabs, selectedTabIndex, tabStyle, onTabSelected, Modifier, enabled)
            }
        }
    } else {
        SourcePillsMiuix(tabs, selectedTabIndex, tabStyle, onTabSelected, modifier, enabled)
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
            val minimum = SourceTabMinWidth.roundToPx()
            val gap = SourceTabGap.roundToPx()
            // 官方纯文字标签的内部留白固定，宽度预估需与它保持一致。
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
private fun SourcePillsMiuix(
    tabs: List<SourcePillTab>,
    selectedTabIndex: Int,
    tabStyle: SearchSourceTabStyle,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier,
    enabled: Boolean,
) {
    val scrollState = rememberScrollState()
    val floatingSurface = LocalFloatingSearchSurfaceMiuix.current
    val glass = floatingSurface?.backdrop != null
    val baseStyle = PillButtonDefaults.style(PillButtonSize.Medium)
    val style = if (glass) {
        baseStyle.copy(
            height = SourceTabHeight,
            shape = GlassTabRowDefaults.shape(SourceTabHeight),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            textStyle = MiuixTheme.textStyles.body2,
            selectedTextStyle = MiuixTheme.textStyles.subtitle,
        )
    } else baseStyle
    val bringIntoViewRequesters = remember(tabs.size) {
        List(tabs.size) { BringIntoViewRequester() }
    }

    LaunchedEffect(selectedTabIndex, bringIntoViewRequesters, tabStyle) {
        // 切换玻璃材质和标签文字后，按新布局请求可见区域。
        if (glass) withFrameNanos {}
        bringIntoViewRequesters.getOrNull(selectedTabIndex)?.bringIntoView()
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState, enabled = enabled)
            .padding(horizontal = 12.dp, vertical = if (floatingSurface != null) 6.dp else 0.dp),
        horizontalArrangement = Arrangement.spacedBy(if (glass) SourceTabGap else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEachIndexed { index, tab ->
            val selected = index == selectedTabIndex
            val hasIcon = tab.imageVector != null || tab.iconPath != null
            val showIcon = tabStyle != SearchSourceTabStyle.TEXT_ONLY && hasIcon
            val showText = tabStyle != SearchSourceTabStyle.ICON_ONLY || !showIcon
            val iconTint = if (selected) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurface

            PillButton(
                text = tab.label,
                selected = selected,
                enabled = enabled,
                showText = showText,
                style = style,
                modifier = Modifier.bringIntoViewRequester(bringIntoViewRequesters[index])
                    .then(if (glass) Modifier.widthIn(min = if (showText) SourceTabMinWidth else SourceTabHeight) else Modifier)
                    .then(if (floatingSurface != null) Modifier.floatingSearchSurfaceMiuix(floatingSurface, selected) else Modifier),
                colors = if (floatingSurface != null) PillButtonDefaults.colors(
                    selectedContainerColor = Color.Transparent,
                    containerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                ) else PillButtonDefaults.colors(
                    containerColor = MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                ),
                onClick = { onTabSelected(index) },
                leading = if (showIcon) {
                    { SourcePillTabIconMiuix(tab, iconTint) }
                } else {
                    null
                },
            )
        }
    }
}

@Composable
private fun SourcePillTabIconMiuix(
    tab: SourcePillTab,
    tint: Color,
) {
    val imageVector = tab.imageVector
    if (imageVector != null) {
        Icon(
            imageVector = imageVector,
            contentDescription = tab.label,
            modifier = Modifier.size(16.dp),
            tint = tint,
        )
    } else {
        PluginIcon(iconPath = tab.iconPath, contentDescription = tab.label, size = 18.dp)
    }
}
