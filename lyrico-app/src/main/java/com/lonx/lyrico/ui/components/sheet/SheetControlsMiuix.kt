package com.lonx.lyrico.ui.components.sheet

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import com.lonx.lyrico.ui.components.effect.MiuixPanelBackdrop
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.IconButtonDefaults
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun MiuixSheetCard(
    modifier: Modifier = Modifier,
    color: Color = MiuixTheme.colorScheme.secondaryContainer,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (LocalMiuixBackdrop.current is MiuixPanelBackdrop) {
        GlassCard(modifier = modifier, content = content)
    } else {
        Card(
            modifier = modifier,
            colors = CardDefaults.defaultColors(color = color),
            content = content,
        )
    }
}

@Composable
internal fun MiuixSheetIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color.Unspecified,
    content: @Composable () -> Unit,
) {
    val panel = LocalMiuixBackdrop.current as? MiuixPanelBackdrop
    if (panel != null) {
        GlassIconButton(
            onClick = onClick,
            modifier = modifier,
            backdrop = panel.parent,
            inheritTopBarMaterial = false,
            size = IconButtonDefaults.MinHeight,
            content = content,
        )
    } else {
        IconButton(onClick = onClick, modifier = modifier, backgroundColor = backgroundColor, content = content)
    }
}
