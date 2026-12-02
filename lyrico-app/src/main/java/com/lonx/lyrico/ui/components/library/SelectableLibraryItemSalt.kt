@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.library

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text as SaltText

@Composable
internal fun selectableLibraryItemColorsSalt(): LibrarySelectionColors = LibrarySelectionColors(
    selection = SaltTheme.colors.highlight,
    surface = SaltTheme.colors.background,
)

@Composable
internal fun SelectableLibraryItemLabelsSalt(
    swipeSelectionLabel: String,
    swipeSelectionSecondaryLabel: String?,
    selectionColor: Color,
) {
    SaltText(
        text = swipeSelectionLabel,
        color = selectionColor,
        style = SaltTheme.textStyles.sub,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Clip
    )

    swipeSelectionSecondaryLabel?.let { secondaryLabel ->
        SaltText(
            text = secondaryLabel,
            color = selectionColor,
            style = SaltTheme.textStyles.sub,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
    }
}
