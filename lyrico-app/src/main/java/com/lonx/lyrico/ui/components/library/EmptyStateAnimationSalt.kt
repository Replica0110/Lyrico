@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.library

import androidx.compose.runtime.Composable
import com.moriafly.salt.ui.SaltTheme

@Composable
internal fun EmptyStateAnimationSalt(kind: EmptyStateKind, compact: Boolean) {
    EmptyStateAnimationContent(
        kind = kind,
        compact = compact,
        accent = SaltTheme.colors.highlight,
        surface = SaltTheme.colors.subBackground,
    )
}
