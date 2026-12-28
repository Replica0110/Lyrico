package com.lonx.lyrico.ui.components.button

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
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
internal fun pillButtonColorsMiuix(): PillButtonColors = PillButtonColors(
    selectedContainerColor = MiuixTheme.colorScheme.primary,
    selectedContentColor = MiuixTheme.colorScheme.onPrimary,
    containerColor = MiuixTheme.colorScheme.surface,
    contentColor = MiuixTheme.colorScheme.onSurface,
    disabledContainerColor = MiuixTheme.colorScheme.surface,
    disabledContentColor = MiuixTheme.colorScheme.disabledOnSurface,
)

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
    val hasText = showText && text.isNotBlank()
    val hasLeading = leading != null
    val hasTrailing = trailing != null
    val iconOnly = !hasText && (hasLeading || hasTrailing)

    Button(
        onClick = onClick,
        modifier = modifier.height(style.height),
        enabled = enabled,
        cornerRadius = style.height / 2,
        minWidth = 0.dp,
        minHeight = style.height,
        insideMargin = if (iconOnly) style.iconOnlyPadding else style.contentPadding,
        colors = ButtonDefaults.buttonColors(
            color = colors.containerColor(selected, enabled = true),
            contentColor = colors.contentColor(selected, enabled = true),
            disabledColor = colors.disabledContainerColor,
            disabledContentColor = colors.disabledContentColor,
        ),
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
                color = colors.contentColor(selected, enabled),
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
