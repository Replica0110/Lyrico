package com.lonx.lyrico.ui.screens.plugin

import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape

internal data class PluginManagerVisuals(
    val contentPadding: @Composable (PaddingValues) -> PaddingValues,
    val listModifier: Modifier,
    val overscroll: OverscrollEffect?,
    val itemShape: Shape,
)
