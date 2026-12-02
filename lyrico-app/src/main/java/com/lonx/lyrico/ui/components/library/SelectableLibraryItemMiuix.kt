package com.lonx.lyrico.ui.components.library

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun selectableLibraryItemColorsMiuix(): LibrarySelectionColors = LibrarySelectionColors(
    selection = MiuixTheme.colorScheme.primary,
    surface = MiuixTheme.colorScheme.surface,
)

@Composable
internal fun SelectableLibraryItemLabelsMiuix(
    swipeSelectionLabel: String,
    swipeSelectionSecondaryLabel: String?,
    selectionColor: Color,
) {
    Text(
        text = swipeSelectionLabel,
        color = selectionColor,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Clip
    )

    swipeSelectionSecondaryLabel?.let { secondaryLabel ->
        Text(
            text = secondaryLabel,
            color = selectionColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
    }
}
