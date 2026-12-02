package com.lonx.lyrico.ui.components.library

import androidx.compose.runtime.Composable
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun EmptyStateAnimationMiuix(kind: EmptyStateKind, compact: Boolean) {
    EmptyStateAnimationContent(
        kind = kind,
        compact = compact,
        accent = MiuixTheme.colorScheme.primary,
        surface = MiuixTheme.colorScheme.surfaceContainer,
    )
}
