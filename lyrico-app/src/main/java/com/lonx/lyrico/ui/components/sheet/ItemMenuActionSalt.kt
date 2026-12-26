@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.sheet

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.moriafly.salt.ui.Item
import com.moriafly.salt.ui.SaltTheme

@Composable
internal fun ItemMenuActionSalt(
    title: String,
    icon: ImageVector?,
    tone: PreferenceIconTone = PreferenceIconTone.Tools,
    summary: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val color = if (tone == PreferenceIconTone.Danger) SaltTheme.colors.error else SaltTheme.colors.text
    Item(
        text = title,
        sub = summary,
        iconPainter = icon?.let { rememberVectorPainter(it) },
        textColor = color,
        iconColor = tone.color(),
        enabled = enabled,
        onClick = onClick,
    )
}
