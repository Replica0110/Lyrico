package com.lonx.lyrico.ui.components.sheet

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val LocalGlassSheet = compositionLocalOf { false }

/** Use the active sheet's material, including RC06's dark non-Monet card contrast. */
@Composable
internal fun MiuixSheetCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (LocalGlassSheet.current) {
        if (onClick == null) GlassCard(modifier = modifier, content = content)
        else GlassCard(modifier = modifier, showIndication = true, onClick = onClick, content = content)
    } else {
        val scheme = MiuixTheme.colorScheme
        val colors = if (!MiuixTheme.isDynamicColor && scheme.background.luminance() < 0.5f) {
            CardDefaults.defaultColors(color = scheme.secondaryContainer)
        } else CardDefaults.defaultColors()
        if (onClick == null) Card(modifier = modifier, colors = colors, content = content)
        else Card(modifier = modifier, colors = colors, showIndication = true, onClick = onClick, content = content)
    }
}
