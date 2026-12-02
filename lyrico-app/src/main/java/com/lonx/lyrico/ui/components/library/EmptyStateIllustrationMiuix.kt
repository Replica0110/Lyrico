package com.lonx.lyrico.ui.components.library

import androidx.compose.runtime.Composable
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun EmptyStateIllustrationMiuix(compact: Boolean) {
    EmptyStateIllustrationContent(
        compact = compact,
        accent = MiuixTheme.colorScheme.primary,
        surface = MiuixTheme.colorScheme.surfaceContainer,
    )
}
