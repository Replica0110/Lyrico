package com.lonx.lyrico.ui.components.bar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.card.miuixPageCardGlass
import com.lonx.lyrico.ui.components.effect.LocalFloatingSearchSurfaceMiuix
import com.lonx.lyrico.ui.components.effect.LocalMiuixPageBackdrop
import com.lonx.lyrico.ui.components.effect.floatingSearchSurfaceMiuix
import com.lonx.lyrico.ui.components.icons.LucideIcons
import top.yukonga.miuix.kmp.glass.GlassSearchOverlayDefaults
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.glass.GlassTextFieldDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun InputFieldMiuix(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    enabled: Boolean = true,
    onSearch: ((String) -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    interactionSource: MutableInteractionSource,
) {
    val textColor = MiuixTheme.colorScheme.onSurface
    val floatingSurface = LocalFloatingSearchSurfaceMiuix.current
    val hintColor = if (floatingSurface == null) {
        MiuixTheme.colorScheme.onSurfaceVariantSummary
    } else {
        MiuixTheme.colorScheme.onSurfaceContainerHigh
    }
    val textStyle = MiuixTheme.textStyles.paragraph.copy(color = textColor)

    val defaultLeadingIcon: @Composable () -> Unit = {
        Icon(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp),
            imageVector = LucideIcons.Search,
            tint = hintColor,
            contentDescription = null
        )
    }

    val defaultTrailingIcon: @Composable () -> Unit = {
        AnimatedVisibility(
            visible = state.text.isNotEmpty(),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier.padding(start = 8.dp, end = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Icon(
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable(
                        indication = null,
                        interactionSource = interactionSource,
                    ) { state.clearText() },
                    imageVector = LucideIcons.Close,
                    tint = MiuixTheme.colorScheme.onSurfaceContainerHighest,
                    contentDescription = stringResource(R.string.action_clear_search),
                )
            }
        }
    }

    val pageBackdrop = if (floatingSurface == null) LocalMiuixPageBackdrop.current else null
    val height = if (floatingSurface?.backdrop != null) GlassSearchOverlayDefaults.BarHeight else 45.dp
    val glassSurface = when {
        floatingSurface?.backdrop != null -> Modifier.floatingSearchSurfaceMiuix(floatingSurface)
        pageBackdrop != null -> Modifier.miuixPageCardGlass(pageBackdrop, height / 2)
        else -> null
    }
    if (glassSurface != null) {
        GlassTextField(
            state = state,
            modifier = modifier.heightIn(min = height).then(glassSurface),
            insideMargin = DpSize(16.dp, 0.dp),
            cornerRadius = height / 2,
            colors = if (pageBackdrop != null) {
                GlassTextFieldDefaults.textFieldColors(backgroundColor = Color.Transparent, labelColor = hintColor)
            } else {
                GlassTextFieldDefaults.textFieldColors(backgroundColor = Color.Transparent)
            },
            label = placeholder,
            useLabelAsPlaceholder = true,
            enabled = enabled,
            textStyle = textStyle,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            onKeyboardAction = { onSearch?.invoke(state.text.toString()) },
            lineLimits = TextFieldLineLimits.SingleLine,
            interactionSource = interactionSource,
            leadingIcon = leadingIcon ?: defaultLeadingIcon,
            trailingIcon = trailingIcon ?: defaultTrailingIcon,
        )
        return
    }

    BasicTextField(
        state = state,
        enabled = enabled,
        textStyle = textStyle,
        cursorBrush = SolidColor(
            MiuixTheme.colorScheme.primary
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onKeyboardAction = {
            onSearch?.invoke(state.text.toString())
        },
        lineLimits = TextFieldLineLimits.SingleLine,
        interactionSource = interactionSource,
        modifier = modifier,
        decorator = { innerTextField ->
            val pillShape = RoundedCornerShape(50)
            Box(
                modifier = if (floatingSurface != null) {
                    Modifier.floatingSearchSurfaceMiuix(floatingSurface)
                } else {
                    Modifier.background(
                        color = MiuixTheme.colorScheme.surfaceContainer,
                        shape = pillShape,
                    )
                },
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    (leadingIcon ?: defaultLeadingIcon)()

                    Box(
                        modifier = Modifier
                            .weight(1f, fill = true)
                            .heightIn(min = height),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (state.text.isEmpty() && placeholder.isNotEmpty()) {
                            Text(
                                text = placeholder,
                                style = MiuixTheme.textStyles.main.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = hintColor
                                ),
                                maxLines = 1
                            )
                        }
                        innerTextField()
                    }

                    (trailingIcon ?: defaultTrailingIcon)()
                }
            }
        },
    )
}
