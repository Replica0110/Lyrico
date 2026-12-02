@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.effect

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.moriafly.salt.ui.popup.PopupMenuBackdrop

@Composable
internal fun PopupMenuBackdropSalt(enabled: Boolean, modifier: Modifier, content: @Composable BoxScope.() -> Unit) {
    PopupMenuBackdrop(modifier = modifier, enabled = enabled, content = content)
}
