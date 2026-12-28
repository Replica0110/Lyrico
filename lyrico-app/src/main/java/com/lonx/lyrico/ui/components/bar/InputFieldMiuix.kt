package com.lonx.lyrico.ui.components.bar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.effect.LocalFloatingSearchSurfaceMiuix
import com.lonx.lyrico.ui.components.effect.SearchPillBackground
import com.lonx.lyrico.ui.components.effect.originalSearchSurface
import com.lonx.lyrico.ui.components.icons.GlassIcons
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.TopBarIcons
import top.yukonga.miuix.kmp.basic.SearchClearButton
import top.yukonga.miuix.kmp.glass.GlassSearchOverlayDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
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
    if (floatingSurface?.backdrop != null) {
        val colors = MiuixTheme.colorScheme
        val focus = remember { FocusRequester() }
        val keyboard = LocalSoftwareKeyboardController.current
        BasicTextField(
            state = state,
            modifier = modifier.height(GlassSearchOverlayDefaults.BarHeight).focusRequester(focus),
            enabled = enabled,
            interactionSource = interactionSource,
            textStyle = MiuixTheme.textStyles.body1.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            onKeyboardAction = { onSearch?.invoke(state.text.toString()) },
            lineLimits = TextFieldLineLimits.SingleLine,
            decorator = { field ->
                Box(Modifier.fillMaxSize()) {
                    SearchPillBackground(floatingSurface, Modifier.matchParentSize())
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (leadingIcon != null) leadingIcon() else {
                            Icon(GlassIcons.Search, null, Modifier.size(28.dp), tint = colors.onSurfaceContainerHigh)
                        }
                        Box(Modifier.weight(1f)) {
                            if (state.text.isEmpty()) {
                                Text(placeholder, color = colors.onSurfaceContainerHigh, style = MiuixTheme.textStyles.body1, maxLines = 1)
                            }
                            field()
                        }
                        if (trailingIcon != null) trailingIcon() else if (state.text.isNotEmpty()) {
                            SearchClearButton(
                                onClick = {
                                    state.clearText()
                                    focus.requestFocus()
                                    keyboard?.show()
                                },
                                modifier = Modifier.size(24.dp),
                                contentDescription = stringResource(R.string.action_clear_search),
                            )
                        }
                    }
                }
            },
        )
        return
    }
    val textStyle = MiuixTheme.textStyles.paragraph.copy(color = textColor)

    val defaultLeadingIcon: @Composable () -> Unit = {
        Icon(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp),
            painter = rememberSymbolPainter(MiuixIcons.Symbol.Search, defaultSize = 20.dp),
            tint = MiuixTheme.colorScheme.onSurfaceContainerHigh,
            contentDescription = null
        )
    }

    val defaultTrailingIcon: @Composable () -> Unit = {
        AnimatedVisibility(
            visible = state.text.isNotEmpty(),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            SearchClearButton(
                onClick = { state.clearText() },
                modifier = Modifier.padding(start = 8.dp, end = 16.dp),
                contentDescription = stringResource(R.string.action_clear_search),
            )
        }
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
                    Modifier.originalSearchSurface()
                } else {
                    Modifier.background(
                        color = MiuixTheme.colorScheme.surfaceContainerHigh,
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
                            .heightIn(min = 45.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (state.text.isEmpty() && placeholder.isNotEmpty()) {
                            Text(
                                text = placeholder,
                                style = MiuixTheme.textStyles.main.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MiuixTheme.colorScheme.onSurfaceContainerHigh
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

@Composable
internal fun SearchSubmitButtonMiuix(onSubmit: () -> Unit) {
    if (LocalGlassTopBar.current) {
        MiuixTopBarIconButton(onClick = onSubmit) {
            Icon(TopBarIcons.Search, stringResource(R.string.action_search), tint = MiuixTheme.colorScheme.primary)
        }
    } else {
        top.yukonga.miuix.kmp.basic.IconButton(
            onClick = onSubmit,
            modifier = Modifier.size(44.dp).originalSearchSurface(),
            cornerRadius = 22.dp,
        ) {
            Icon(LucideIcons.Search, stringResource(R.string.action_search), tint = MiuixTheme.colorScheme.primary)
        }
    }
}
