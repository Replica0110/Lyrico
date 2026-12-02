package com.lonx.lyrico.ui.components.library

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine

@Composable
internal fun LibraryAlbumSurface(modifier: Modifier, onClick: () -> Unit,
    onLongClick: (() -> Unit)?, content: @Composable () -> Unit) {
    val view = androidx.compose.ui.platform.LocalView.current
    val onLongPress = onLongClick?.let { action ->
        { view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS); action() }
    }
    when (LocalUiEngine.current) {
        UiEngine.SALT -> LibraryAlbumSurfaceSalt(modifier, onClick, onLongPress, content)
        UiEngine.MIUIX -> LibraryAlbumSurfaceMiuix(modifier, onClick, onLongPress, content)
    }
}
