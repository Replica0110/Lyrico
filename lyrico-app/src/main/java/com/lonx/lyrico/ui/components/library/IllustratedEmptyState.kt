package com.lonx.lyrico.ui.components.library

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.theme.LocalUiEngine

@Composable
fun IllustratedEmptyState(
    title: String,
    summary: String? = null,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: () -> Unit = {},
    icon: ImageVector = LucideIcons.ArrowRight,
    illustration: @Composable (compact: Boolean) -> Unit,
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> IllustratedEmptyStateSalt(
            title, summary, compact, modifier, actionText, onAction, icon, illustration,
        )
        UiEngine.MIUIX -> IllustratedEmptyStateMiuix(
            title, summary, compact, modifier, actionText, onAction, icon, illustration,
        )
    }
}
