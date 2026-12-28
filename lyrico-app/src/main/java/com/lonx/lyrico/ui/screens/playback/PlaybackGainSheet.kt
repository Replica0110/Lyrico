@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.playback

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.platform.audio.PlaybackGain
import com.lonx.lyrico.ui.components.sheet.ItemMenuBottomSheet
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.ItemCheck
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import java.util.Locale

@Composable
internal fun PlaybackGainSheet(
    show: Boolean,
    gain: PlaybackGain,
    selected: PlaybackGain.Level?,
    onSelect: (PlaybackGain.Level?) -> Unit,
    onClose: () -> Unit,
) {
    ItemMenuBottomSheet(show, stringResource(R.string.group_replay_gain), onClose) {
        @Composable
        fun option(label: Int, level: PlaybackGain.Level?, enabled: Boolean) {
            val title = stringResource(label)
            val checked = enabled && selected === level
            val summary = level?.let {
                fun db(value: Double) = "%+.2f dB".format(Locale.US, if (value == 0.0) 0.0 else value)
                val tag = db(it.tagDb)
                val applied = db(it.appliedDb)
                if (tag == applied) tag else stringResource(R.string.playback_gain_limited, tag, applied)
            }
            if (LocalUiEngine.current == UiEngine.SALT) {
                ItemCheck(text = title, sub = summary, state = checked, enabled = enabled,
                    onChange = { if (it && enabled) onSelect(level) })
            } else {
                RadioButtonPreference(title = title, summary = summary, selected = checked, enabled = enabled,
                    onClick = { if (enabled) onSelect(level) })
            }
        }
        option(R.string.playback_gain_off, null, enabled = true)
        option(R.string.label_replaygain_track_gain, gain.track, enabled = gain.track != null)
        option(R.string.label_replaygain_album_gain, gain.album, enabled = gain.album != null)
    }
}
