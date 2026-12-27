package com.lonx.lyrico.ui.screens.playback

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.PlaybackLyricsStyle
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.domain.lyrics.LyricsPreviewTimeline
import com.lonx.lyrico.ui.components.preference.SettingsItemPresentation
import com.lonx.lyrico.ui.components.preference.SettingsItemsMiuix
import com.lonx.lyrico.ui.components.preference.SettingsItemsSalt
import com.lonx.lyrico.ui.components.sheet.ActionBottomSheet
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.RoundedColumn
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

@Composable
internal fun LyricsSettingsSheet(
    show: Boolean,
    timeline: LyricsPreviewTimeline,
    style: PlaybackLyricsStyle,
    body: TextStyle,
    onPreviewSize: (Int) -> Unit,
    onSizeChangeFinished: () -> Unit,
    onCommit: (PlaybackLyricsStyle) -> Unit,
    onClose: () -> Unit,
) {
    ActionBottomSheet(
        show = show,
        title = stringResource(R.string.playback_lyrics_settings),
        onDismissRequest = onClose,
    ) {
        val rows: @Composable SettingsItemPresentation.() -> Unit = {
            val sizes = PlaybackLyricsStyle.SIZE_RANGE
            Range(
                title = stringResource(R.string.playback_text_size),
                value = style.sizeSp.toFloat(),
                valueText = style.sizeSp.toString(),
                valueRange = sizes.first.toFloat()..sizes.last.toFloat(),
                steps = sizes.last - sizes.first - 1,
                onValueChange = { onPreviewSize(it.roundToInt().coerceIn(sizes)) },
                onValueChangeFinished = onSizeChangeFinished,
            )
            Toggle(stringResource(R.string.playback_bold), style.bold, { onCommit(style.copy(bold = it)) })
            LyricsFontPicker(selected = style.font, bold = style.bold, body = body) { onCommit(style.copy(font = it)) }
            if (timeline.hasRuby) {
                Toggle(stringResource(R.string.playback_ruby), style.ruby, { onCommit(style.copy(ruby = it)) })
            }
            if (timeline.hasRomanization) {
                Toggle(stringResource(R.string.roma), style.romanization, { onCommit(style.copy(romanization = it)) })
            }
            if (timeline.hasTranslation) {
                Toggle(stringResource(R.string.translation), style.translation, { onCommit(style.copy(translation = it)) })
            }
        }
        when (LocalUiEngine.current) {
            UiEngine.SALT -> RoundedColumn { rows(SettingsItemsSalt) }
            UiEngine.MIUIX -> Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer),
            ) { rows(SettingsItemsMiuix) }
        }
    }
}
