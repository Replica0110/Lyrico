package com.lonx.lyrico.ui.components.icons

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun PreferenceIconMiuix(
    imageVector: ImageVector,
    tone: PreferenceIconTone = PreferenceIconTone.Tools,
    modifier: Modifier = Modifier.padding(end = 6.dp),
    enabled: Boolean = true,
) {
    Icon(
        imageVector = imageVector,
        contentDescription = null,
        modifier = modifier.size(24.dp),
        tint = tone.color().let { if (enabled) it else it.copy(alpha = 0.38f) },
    )
}

@Composable
internal fun PreferenceIconTone.colorMiuix(): Color {
    val dark = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    return when (this) {
        PreferenceIconTone.Appearance -> if (dark) Color(0xFFBF9AFF) else Color(0xFF8950E6)
        PreferenceIconTone.Library -> if (dark) Color(0xFFF3B85E) else Color(0xFFC47B08)
        PreferenceIconTone.Lyrics -> if (dark) Color(0xFF65D8A0) else Color(0xFF189965)
        PreferenceIconTone.Tools -> if (dark) Color(0xFF7DB5FF) else Color(0xFF2979E8)
        PreferenceIconTone.Teal -> if (dark) Color(0xFF5AD5CB) else Color(0xFF08998F)
        PreferenceIconTone.Orange -> if (dark) Color(0xFFFFAC76) else Color(0xFFDB741F)
        PreferenceIconTone.Pink -> if (dark) Color(0xFFF393C5) else Color(0xFFD94C91)
        PreferenceIconTone.Gold -> if (dark) Color(0xFFE9C157) else Color(0xFFAF850A)
        PreferenceIconTone.Danger -> MiuixTheme.colorScheme.error
    }
}
