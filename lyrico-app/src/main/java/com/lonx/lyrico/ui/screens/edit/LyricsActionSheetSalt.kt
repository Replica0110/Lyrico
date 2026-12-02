package com.lonx.lyrico.ui.screens.edit

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.moriafly.salt.ui.ItemSwitcher


@Composable
internal fun LyricsInputLimitSwitchSalt(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    ItemSwitcher(
        iconPainter = rememberVectorPainter(LucideIcons.Captions),
        iconColor = PreferenceIconTone.Appearance.color(),
        text = stringResource(R.string.limit_lyrics_input_lines),
        sub = stringResource(R.string.limit_lyrics_input_lines_hint),
        state = checked,
        onChange = onCheckedChange,
    )
}
