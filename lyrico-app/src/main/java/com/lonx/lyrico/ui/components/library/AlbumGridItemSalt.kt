@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.moriafly.salt.ui.SaltTheme

@Composable
internal fun rememberAlbumGridTextStyleSalt(columns: Int): AlbumGridTextStyle {
    val styles = SaltTheme.textStyles
    return remember(columns, styles) { AlbumGridTextStyle(styles.main, styles.sub, 1) }
}
