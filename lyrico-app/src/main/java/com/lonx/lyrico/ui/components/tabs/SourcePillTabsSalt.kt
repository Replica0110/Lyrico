@file:OptIn(
    com.moriafly.salt.ui.UnstableSaltUiApi::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class,
)

package com.lonx.lyrico.ui.components.tabs

import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.song.search.SearchSourceTabStyle
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.button.PillButtonSize
import com.lonx.lyrico.ui.components.effect.LocalFloatingSearchSurfaceSalt
import com.lonx.lyrico.ui.components.effect.floatingSearchSurfaceSalt
import com.lonx.lyrico.ui.components.plugin.PluginIcon
import com.moriafly.salt.ui.Icon
import com.moriafly.salt.ui.SaltTheme

@Composable
internal fun SourcePillTabRowSalt(
    tabs: List<SourcePillTab>,
    selectedTabIndex: Int,
    tabStyle: SearchSourceTabStyle,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val scrollState = rememberScrollState()
    val floatingSurface = LocalFloatingSearchSurfaceSalt.current
    val bringIntoViewRequesters = remember(tabs.size) {
        List(tabs.size) { BringIntoViewRequester() }
    }

    LaunchedEffect(selectedTabIndex, bringIntoViewRequesters) {
        bringIntoViewRequesters.getOrNull(selectedTabIndex)?.bringIntoView()
    }

    CompositionLocalProvider(LocalBringIntoViewSpec provides TabBringIntoViewSpec) {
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
                val iconTint = if (selected) SaltTheme.colors.onHighlight else SaltTheme.colors.text

                PillButton(
                    text = tab.label,
                    selected = selected,
                    enabled = enabled,
                    showText = showText,
                    style = PillButtonDefaults.style(PillButtonSize.Medium),
                    modifier = Modifier.bringIntoViewRequester(bringIntoViewRequesters[index]).then(
                        if (floatingSurface != null) Modifier.floatingSearchSurfaceSalt(floatingSurface, selected) else Modifier,
                    ),
                    colors = if (floatingSurface != null) PillButtonDefaults.colors(
                        selectedContainerColor = Color.Transparent,
                        containerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                    ) else PillButtonDefaults.colors(),
                    onClick = { onTabSelected(index) },
                    leading = if (showIcon) {
                        { SourcePillTabIconSalt(tab, iconTint) }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

@Composable
private fun SourcePillTabIconSalt(
    tab: SourcePillTab,
    tint: Color,
) {
    val imageVector = tab.imageVector
    if (imageVector != null) {
        Icon(
            painter = rememberVectorPainter(imageVector),
            contentDescription = tab.label,
            modifier = Modifier.size(16.dp),
            tint = tint,
        )
    } else {
        PluginIcon(iconPath = tab.iconPath, contentDescription = tab.label, size = 18.dp)
    }
}

// A horizontal tab scroller owns its viewport; the screen's vertical chrome insets
// must not become impossible scroll targets within this smaller container.
private object TabBringIntoViewSpec : BringIntoViewSpec {}
