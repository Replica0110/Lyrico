@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.scaffold

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.lonx.lyrico.ui.components.message.MessageTopBarInset
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.screen.BasicScreen
import com.moriafly.salt.ui.screen.BasicScreenDefaults
import com.moriafly.salt.ui.screen.BasicScreenStyle

/** Native title bar, content insets and overlay ownership. */
@Composable
internal fun SaltScreen(
    actionButton: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    toolButtons: (@Composable () -> Unit)? = null,
    contentPadding: PaddingValues = BasicScreenDefaults.ContentPadding,
    overlay: (@Composable BoxScope.(PaddingValues) -> Unit)? = null,
    style: BasicScreenStyle = SaltTheme.basicScreenStyle,
    content: @Composable BoxScope.(PaddingValues) -> Unit,
) {
    BasicScreen(
        actionButton = actionButton,
        modifier = modifier,
        title = title,
        subtitle = subtitle,
        toolButtons = toolButtons,
        contentPadding = contentPadding,
        style = style,
        overlay = overlay,
        content = { padding ->
            MessageTopBarInset(padding.calculateTopPadding())
            content(padding)
        },
    )
}
