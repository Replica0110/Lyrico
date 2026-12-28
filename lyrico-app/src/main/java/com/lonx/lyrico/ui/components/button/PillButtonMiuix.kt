package com.lonx.lyrico.ui.components.button

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun pillButtonStyleMiuix(size: PillButtonSize): PillButtonStyle {
    val smallBase = MiuixTheme.textStyles.body2
    val mediumBase = MiuixTheme.textStyles.body2
    val largeBase = MiuixTheme.textStyles.body1
    return when (size) {
        PillButtonSize.Small -> PillButtonStyle(
            height = 28.dp,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            iconOnlyPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp),
            spacing = 4.dp,
            shape = RoundedCornerShape(14.dp),
            textStyle = smallBase.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            ),
            selectedTextStyle = smallBase.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        )

        PillButtonSize.Medium -> PillButtonStyle(
            height = 32.dp,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
            iconOnlyPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            spacing = 5.dp,
            shape = RoundedCornerShape(16.dp),
            textStyle = mediumBase.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            ),
            selectedTextStyle = mediumBase.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        )

        PillButtonSize.Large -> PillButtonStyle(
            height = 38.dp,
            contentPadding = PaddingValues(horizontal = 15.dp, vertical = 7.dp),
            iconOnlyPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            spacing = 6.dp,
            shape = RoundedCornerShape(19.dp),
            textStyle = largeBase.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            ),
            selectedTextStyle = largeBase.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

@Composable
internal fun pillButtonColorsMiuix(): PillButtonColors {
    val scheme = MiuixTheme.colorScheme
    val fill = if (LocalMiuixBackdrop.current != null) GlassDialogButtonDefaults.buttonColors().color else scheme.surface
    return PillButtonColors(
        selectedContainerColor = scheme.primary,
        selectedContentColor = scheme.onPrimary,
        containerColor = fill,
        contentColor = scheme.onSurface,
        disabledContainerColor = fill,
        disabledContentColor = scheme.disabledOnSurface,
    )
}

@Composable
internal fun PillButtonColors.inlineIconOnGlass(): PillButtonColors {
    if (LocalMiuixBackdrop.current == null) return this
    return copy(containerColor = Color.Transparent, disabledContainerColor = Color.Transparent)
}

@Composable
internal fun PillButtonMiuix(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    showText: Boolean = true,
    style: PillButtonStyle = pillButtonStyleMiuix(PillButtonSize.Medium),
    colors: PillButtonColors = pillButtonColorsMiuix(),
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val containerColor = colors.containerColor(
        selected = selected,
        enabled = enabled
    )

    val contentColor = colors.contentColor(
        selected = selected,
        enabled = enabled
    )

    val hasText = showText && text.isNotBlank()
    val hasLeading = leading != null
    val hasTrailing = trailing != null
    val iconOnly = !hasText && (hasLeading || hasTrailing)

    val padding = if (iconOnly) style.iconOnlyPadding else style.contentPadding
    val content: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leading != null) {
                leading()
            }

            if (leading != null && hasText) {
                Spacer(modifier = Modifier.width(style.spacing))
            }

            if (hasText) {
                val textStyle = if (selected) style.selectedTextStyle else style.textStyle
                Text(
                    text = text,
                    style = textStyle,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (trailing != null && hasText) {
                Spacer(modifier = Modifier.width(style.spacing))
            }

            if (trailing != null) {
                trailing()
            }
        }
    }
    if (LocalMiuixBackdrop.current != null) {
        GlassDialogButton(
            onClick = onClick,
            modifier = modifier.height(style.height),
            enabled = enabled,
            cornerRadius = style.height / 2,
            minHeight = style.height,
            minWidth = 0.dp,
            insideMargin = padding,
            colors = ButtonDefaults.buttonColors(
                color = containerColor,
                contentColor = contentColor,
                disabledColor = colors.disabledContainerColor,
                disabledContentColor = colors.disabledContentColor,
            ),
        ) { content() }
    } else {
        Box(
            modifier = modifier.height(style.height).clip(style.shape)
                .background(containerColor).clickable(enabled = enabled, onClick = onClick).padding(padding),
            contentAlignment = Alignment.Center,
        ) { content() }
    }
}
