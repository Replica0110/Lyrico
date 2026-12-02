package com.lonx.lyrico.ui.components.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun rememberAlbumGridTextStyleMiuix(columns: Int): AlbumGridTextStyle {
    val textStyles = MiuixTheme.textStyles

    return remember(columns, textStyles) {
        when (columns) {
            2 -> AlbumGridTextStyle(
                title = textStyles.body2,
                summary = textStyles.footnote1,
                titleMaxLines = 1
            )

            3 -> AlbumGridTextStyle(
                title = textStyles.body2,
                summary = textStyles.footnote1,
                titleMaxLines = 1
            )

            else -> AlbumGridTextStyle(
                title = textStyles.subtitle,
                summary = textStyles.footnote2,
                titleMaxLines = 1
            )
        }
    }
}
