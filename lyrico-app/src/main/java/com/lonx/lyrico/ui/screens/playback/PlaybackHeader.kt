@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.playback

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.input.MiuixMenuButton
import com.lonx.lyrico.ui.playback.LyricsAudition
import com.lonx.lyrico.ui.playback.PreviewSong
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.lonx.lyrico.ui.theme.LyricoColors
import com.moriafly.salt.ui.popup.PopupMenu
import com.moriafly.salt.ui.popup.PopupMenuItem
import com.moriafly.salt.ui.popup.rememberPopupState
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon

@Composable
internal fun PlaybackHeader(
    song: PreviewSong,
    cover: ImageBitmap?,
    body: TextStyle,
    colors: PlaybackColors,
    compact: Boolean,
    editing: Boolean,
    onGainSettings: (() -> Unit)?,
    onClose: () -> Unit,
) {
    val candidate = song.audition as? LyricsAudition.Candidate
    val vertical = if (compact) 2.dp else 12.dp
    Row(
        Modifier.fillMaxWidth().padding(
            start = PlaybackContentInset, end = PlaybackContentInset - 12.dp,
            top = vertical, bottom = if (candidate == null) vertical else 2.dp,
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(if (compact) 40.dp else 52.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(LyricoColors.coverPlaceholder)
                .border(0.5.dp, colors.text.copy(alpha = 0.08f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (cover != null) {
                Image(
                    cover, stringResource(R.string.cd_cover), Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Image(
                    LucideIcons.Music, contentDescription = null,
                    modifier = Modifier.size(22.dp), colorFilter = ColorFilter.tint(LyricoColors.coverPlaceholderIcon),
                )
            }
        }
        Column(
            Modifier.weight(1f).padding(start = 12.dp, end = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            BasicText(
                song.title, Modifier.fillMaxWidth(),
                style = body.copy(color = colors.text, fontSize = 17.sp, lineHeight = 22.sp,
                    fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Start),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            BasicText(
                song.artist.ifBlank { stringResource(R.string.unknown_artist) }, Modifier.fillMaxWidth(),
                style = body.copy(color = colors.secondary, fontSize = 14.sp, lineHeight = 19.sp,
                    textAlign = TextAlign.Start),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        PlaybackIconButton(LucideIcons.ChevronDown, stringResource(R.string.action_close), colors.text, onClick = onClose)
        PlaybackMenu(song.uri, onGainSettings, onClose)
    }
    if (candidate != null) {
        CandidateSource(candidate, song.title, body, colors, editing)
        Spacer(Modifier.height(6.dp))
    }
}

private class PlaybackAction(val label: String, val onClick: () -> Unit)

@Composable
private fun PlaybackMenu(
    uri: String,
    onGainSettings: (() -> Unit)?,
    onClose: () -> Unit,
) {
    var keepAwake by rememberSaveable(uri) { mutableStateOf(false) }
    if (keepAwake) {
        val view = LocalView.current
        DisposableEffect(view) {
            val previous = view.keepScreenOn
            view.keepScreenOn = true
            onDispose { view.keepScreenOn = previous }
        }
    }
    val actions = buildList {
        if (onGainSettings != null) add(PlaybackAction(stringResource(R.string.group_replay_gain), onGainSettings))
        val label = if (keepAwake) R.string.playback_allow_sleep else R.string.playback_keep_awake
        add(PlaybackAction(stringResource(label)) { keepAwake = !keepAwake })
        add(PlaybackAction(stringResource(R.string.playback_end), onClose))
    }
    val more = stringResource(R.string.cd_more_actions)
    if (LocalUiEngine.current == UiEngine.SALT) {
        val popup = rememberPopupState()
        Box {
            SaltIconButton(LucideIcons.EllipsisVertical, more, onClick = popup::expend, size = 48.dp)
            PopupMenu(expanded = popup.expend, onDismissRequest = popup::dismiss) {
                for (action in actions) {
                    PopupMenuItem(text = action.label, onClick = {
                        popup.dismiss()
                        action.onClick()
                    })
                }
            }
        }
    } else {
        MiuixMenuButton(
            entry = DropdownEntry(items = actions.map { DropdownItem(text = it.label, onClick = it.onClick) }),
            minWidth = 48.dp, minHeight = 48.dp,
        ) {
            Icon(LucideIcons.EllipsisVertical, more, modifier = Modifier.size(24.dp))
        }
    }
}
