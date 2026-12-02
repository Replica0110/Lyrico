package com.lonx.lyrico.ui.components.library

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine

/** Shared text semantics; typography and palette are resolved by the active theme. */
@Composable
internal fun LibraryItemText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    style: TextStyle? = null,
) = LibraryItemText(
    text = AnnotatedString(text),
    modifier = modifier,
    color = color,
    fontSize = fontSize,
    fontWeight = fontWeight,
    textAlign = textAlign,
    maxLines = maxLines,
    overflow = overflow,
    style = style,
)

@Composable
internal fun LibraryItemText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    style: TextStyle? = null,
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> LibraryItemTextSalt(
            text, modifier, color, fontSize, fontWeight, textAlign, maxLines, overflow, style,
        )
        UiEngine.MIUIX -> LibraryItemTextMiuix(
            text, modifier, color, fontSize, fontWeight, textAlign, maxLines, overflow, style,
        )
    }
}

internal data class LibraryItemPalette(val secondary: Color, val accent: Color)

@Composable
internal fun libraryItemPalette(): LibraryItemPalette = when (LocalUiEngine.current) {
    UiEngine.SALT -> libraryItemPaletteSalt()
    UiEngine.MIUIX -> libraryItemPaletteMiuix()
}
