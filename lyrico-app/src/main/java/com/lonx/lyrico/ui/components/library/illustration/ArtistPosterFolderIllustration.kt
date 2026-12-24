package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset

@Composable
fun ArtistPosterFolderIllustration(compact: Boolean = false) {
    AnimatedIllustrationCanvas(compact) { colors, phase ->
        drawFolder(colors, 4f * smoothWave(phase))
        drawPortrait(Offset(90f, 69f), 1f)
    }
}
