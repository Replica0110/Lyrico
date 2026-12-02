@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.button

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moriafly.salt.ui.BasicButton
import com.moriafly.salt.ui.ButtonColors
import com.moriafly.salt.ui.Text as SaltText
import com.moriafly.salt.ui.ControlSize
import com.moriafly.salt.ui.SaltTheme

@Composable
internal fun pillButtonStyleSalt(size: PillButtonSize): PillButtonStyle {
    val smallBase = SaltTheme.textStyles.sub
    val mediumBase = SaltTheme.textStyles.main
    val largeBase = SaltTheme.textStyles.main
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
internal fun pillButtonColorsSalt(): PillButtonColors = PillButtonColors(
    selectedContainerColor = SaltTheme.colors.highlight,
    selectedContentColor = SaltTheme.colors.onHighlight,
    containerColor = SaltTheme.colors.subBackground,
    contentColor = SaltTheme.colors.text,
    disabledContainerColor = SaltTheme.colors.subBackground,
    disabledContentColor = SaltTheme.colors.subText,
)

@Composable
internal fun PillButtonSalt(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    showText: Boolean = true,
    style: PillButtonStyle = pillButtonStyleSalt(PillButtonSize.Medium),
    colors: PillButtonColors = pillButtonColorsSalt(),
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val hasText = showText && text.isNotBlank()
    val hasLeading = leading != null
    val hasTrailing = trailing != null
    val iconOnly = !hasText && (hasLeading || hasTrailing)

    BasicButton(
        onClick = onClick, modifier = modifier.heightIn(min = style.height), enabled = enabled,
        size = ControlSize.Small,
        contentPadding = if (iconOnly) style.iconOnlyPadding else style.contentPadding,
        colors = ButtonColors(
            containerColor = if (selected) colors.selectedContainerColor else colors.containerColor,
            contentColor = if (selected) colors.selectedContentColor else colors.contentColor,
            disabledContainerColor = colors.disabledContainerColor,
            disabledContentColor = colors.disabledContentColor,
        ),
    ) {
        leading?.invoke()
        if (hasLeading && hasText) Spacer(Modifier.width(style.spacing))
        // 字号/字重覆盖 Salt 正文字号，否则胶囊会被撑大一圈。
        if (hasText) SaltText(text, maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = if (selected) style.selectedTextStyle else style.textStyle)
        if (hasTrailing && hasText) Spacer(Modifier.width(style.spacing))
        trailing?.invoke()
    }
}
