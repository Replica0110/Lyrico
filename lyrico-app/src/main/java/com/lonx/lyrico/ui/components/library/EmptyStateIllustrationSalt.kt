@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.library

import androidx.compose.runtime.Composable
import com.moriafly.salt.ui.SaltTheme

@Composable
internal fun EmptyStateIllustrationSalt(compact: Boolean) {
    EmptyStateIllustrationContent(
        compact = compact,
        accent = SaltTheme.colors.highlight,
        surface = SaltTheme.colors.subBackground,
    )
}
