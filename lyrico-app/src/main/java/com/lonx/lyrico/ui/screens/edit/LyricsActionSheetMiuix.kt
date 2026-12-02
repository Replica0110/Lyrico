package com.lonx.lyrico.ui.screens.edit

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIcon
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import top.yukonga.miuix.kmp.preference.SwitchPreference


@Composable
internal fun LyricsInputLimitSwitchMiuix(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    SwitchPreference(
        startAction = { PreferenceIcon(LucideIcons.Captions, PreferenceIconTone.Appearance) },
        title = stringResource(R.string.limit_lyrics_input_lines),
        summary = stringResource(R.string.limit_lyrics_input_lines_hint),
        checked = checked,
        onCheckedChange = onCheckedChange,
    )
}
