package com.lonx.lyrico.ui.components.tabs

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.song.search.SearchSourceTabStyle
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.button.PillButtonSize
import com.lonx.lyrico.ui.components.effect.LocalFloatingSearchSurfaceMiuix
import com.lonx.lyrico.ui.components.effect.originalSearchSurface
import com.lonx.lyrico.ui.components.plugin.PluginIcon
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun SourcePillTabRowMiuix(
    tabs: List<SourcePillTab>,
    selectedTabIndex: Int,
    tabStyle: SearchSourceTabStyle,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val scrollState = rememberScrollState()
    val floatingSurface = LocalFloatingSearchSurfaceMiuix.current
    if (floatingSurface?.backdrop != null) {
        GlassSourceTabs(tabs, selectedTabIndex, tabStyle, onTabSelected, modifier, enabled, floatingSurface.backdrop, floatingSurface.raised)
        return
    }
    val bringIntoViewRequesters = remember(tabs.size) {
        List(tabs.size) { BringIntoViewRequester() }
    }

    LaunchedEffect(selectedTabIndex, bringIntoViewRequesters) {
        bringIntoViewRequesters.getOrNull(selectedTabIndex)?.bringIntoView()
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState, enabled = enabled)
            .padding(horizontal = 12.dp, vertical = if (floatingSurface != null) 6.dp else 0.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                style = PillButtonDefaults.style(PillButtonSize.Medium),
                modifier = Modifier.bringIntoViewRequester(bringIntoViewRequesters[index]).then(
                    if (floatingSurface != null) Modifier.originalSearchSurface(selected) else Modifier,
                ),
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
internal fun SourcePillTabIconMiuix(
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
