@file:OptIn(
    com.moriafly.salt.ui.UnstableSaltUiApi::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class,
)

package com.lonx.lyrico.ui.components.bar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.editor.TextFieldBringIntoViewSpec
import com.lonx.lyrico.ui.components.effect.LocalFloatingSearchSurfaceSalt
import com.lonx.lyrico.ui.components.effect.floatingSearchSurfaceSalt
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.moriafly.salt.ui.Icon as SaltIcon
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text as SaltText

@Composable
internal fun InputFieldSalt(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    enabled: Boolean = true,
    onSearch: ((String) -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    interactionSource: MutableInteractionSource,
) {
    val textColor = SaltTheme.colors.text
    val floatingSurface = LocalFloatingSearchSurfaceSalt.current
    val textStyle = SaltTheme.textStyles.main.copy(
        color = textColor, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium
    )

    val defaultLeadingIcon: @Composable () -> Unit = {
        SaltIcon(
            modifier = Modifier.padding(start = 14.dp, end = 8.dp).size(18.dp),
            painter = rememberVectorPainter(LucideIcons.Search),
            tint = SaltTheme.colors.subText,
            contentDescription = null
        )
    }

    val defaultTrailingIcon: @Composable () -> Unit = {
        // Keep the clear-control slot stable so typing does not resize the text viewport.
        Box(Modifier.padding(end = 8.dp).size(40.dp), contentAlignment = Alignment.Center) {
            AnimatedVisibility(
                visible = state.text.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape)
                        .clickable(enabled = enabled, role = Role.Button) { state.clearText() },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier.size(20.dp).background(
                            SaltTheme.colors.subText.copy(alpha = 0.1f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        SaltIcon(
                            painter = rememberVectorPainter(LucideIcons.Close),
                            tint = SaltTheme.colors.subText,
                            contentDescription = stringResource(R.string.action_clear_search),
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }
        }
    }

    CompositionLocalProvider(LocalBringIntoViewSpec provides TextFieldBringIntoViewSpec) {
        BasicTextField(
            state = state,
            enabled = enabled,
            textStyle = textStyle,
            cursorBrush = SolidColor(
                SaltTheme.colors.highlight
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
                        Modifier.floatingSearchSurfaceSalt(floatingSurface)
                    } else {
                        Modifier.background(
                            color = SaltTheme.colors.subBackground,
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
                                .heightIn(min = 40.dp)
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (state.text.isEmpty() && placeholder.isNotEmpty()) {
                                SaltText(
                                    text = placeholder,
                                    style = textStyle,
                                    color = SaltTheme.colors.subText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
}
