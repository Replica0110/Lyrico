@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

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
import androidx.compose.ui.unit.sp
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text

@Composable
internal fun LibraryItemTextSalt(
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
    val saltColors = SaltTheme.colors
    // Tiny cover badges are graphic labels, rather than regular list typography.
    val fixedLabel = fontSize != TextUnit.Unspecified && fontSize <= 10.sp
    val sourceSize = if (fontSize != TextUnit.Unspecified) fontSize else style?.fontSize ?: TextUnit.Unspecified
    val secondary = sourceSize != TextUnit.Unspecified && sourceSize <= 13.sp
    val saltStyle = style ?: when {
        fixedLabel -> SaltTheme.textStyles.sub.copy(fontSize = fontSize)
        secondary -> SaltTheme.textStyles.sub
        else -> SaltTheme.textStyles.main
    }
    val saltColor = if (color != Color.Unspecified) color else if (secondary) saltColors.subText else saltColors.text
    Text(
        text = text,
        modifier = modifier,
        color = saltColor,
        fontWeight = if (secondary && !fixedLabel) null else fontWeight,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = overflow,
        style = saltStyle,
    )
}

@Composable
internal fun libraryItemPaletteSalt() = LibraryItemPalette(SaltTheme.colors.subText, SaltTheme.colors.highlight)
