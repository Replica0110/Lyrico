package com.lonx.lyrico.ui.components.effect

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine

/** Each Android window supplies its own menu source; the inactive engine only lays out its content. */
@Composable
internal fun SaltPopupMenuBackdrop(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    PopupMenuBackdropSalt(LocalUiEngine.current == UiEngine.SALT, modifier, content)
}
