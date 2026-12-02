package com.lonx.lyrico.ui.components.icons

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine

internal enum class PreferenceIconTone {
    Appearance, Library, Lyrics, Tools, Teal, Orange, Pink, Gold, Danger;

    fun forItem(index: Int): PreferenceIconTone = if (this == Danger) Danger else at(index)

    @Composable
    fun color(): Color = when (LocalUiEngine.current) {
        UiEngine.SALT -> colorSalt()
        UiEngine.MIUIX -> colorMiuix()
    }

    companion object {
        private val itemTones = listOf(Appearance, Tools, Library, Lyrics, Pink, Teal, Orange)

        fun at(index: Int): PreferenceIconTone = itemTones[index.mod(itemTones.size)]
    }
}

/** Decorative leading icon; the preference title supplies its accessible name. */
@Composable
internal fun PreferenceIcon(
    imageVector: ImageVector,
    tone: PreferenceIconTone = PreferenceIconTone.Tools,
    modifier: Modifier = Modifier.padding(end = 6.dp),
    enabled: Boolean = true,
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> PreferenceIconSalt(imageVector, tone, modifier, enabled)
        UiEngine.MIUIX -> PreferenceIconMiuix(imageVector, tone, modifier, enabled)
    }
}
