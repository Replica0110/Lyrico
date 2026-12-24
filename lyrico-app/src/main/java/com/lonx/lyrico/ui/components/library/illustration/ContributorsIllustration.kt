package com.lonx.lyrico.ui.components.library.illustration

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset

@Composable
fun ContributorsIllustration(compact: Boolean = false) {
    AnimatedIllustrationCanvas(compact) { colors, phase ->
        drawShadow(colors, width = 70f, y = 107f)
        val lift = 3f * sineWave(phase)
        drawCircle(colors.mint, 30f, Offset(55f, 59f + lift))
        drawPortrait(Offset(55f, 51f + lift), 0.94f)
        drawCircle(colors.honey, 30f, Offset(125f, 59f - lift))
        drawPortrait(Offset(125f, 51f - lift), 0.94f)
        drawCircle(colors.shadow, 38f, Offset(90f, 71f))
        drawCircle(colors.paper, 38f, Offset(90f, 68f))
        drawCircle(colors.primary, 34.5f, Offset(90f, 68f))
        drawPortrait(Offset(90f, 58f), 1.08f)
    }
}
