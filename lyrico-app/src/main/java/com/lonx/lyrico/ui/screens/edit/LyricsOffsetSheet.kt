package com.lonx.lyrico.ui.screens.edit

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.components.sheet.ActionBottomSheet
import com.lonx.lyrico.ui.components.sheet.SheetActionBar
import com.lonx.lyrico.ui.components.sheet.rememberSheetValue
import com.lonx.lyrico.ui.components.text.AppText
import com.lonx.lyrico.ui.components.text.AppTextTone
import com.lonx.lyrico.ui.playback.LyricsAudition
import com.lonx.lyrico.ui.theme.LocalUiEngine
import kotlinx.coroutines.delay

@Composable
internal fun LyricsOffsetSheet(
    editor: LyricsAudition.Editor?,
    onDismiss: () -> Unit,
    onListen: (LyricsAudition.Editor) -> Unit,
) {
    val show = editor != null && !editor.listening && !editor.applied
    val session = rememberSheetValue(editor != null, editor) ?: return
    val messages = LocalTopMessages.current
    val changed = stringResource(R.string.audition_stale)
    val failure = stringResource(R.string.audition_offset_failed)
    val offset = session.manualOffset
    var preview by remember(session) { mutableStateOf(session.lyrics) }
    var hasTiming by remember(session) { mutableStateOf(session.lyrics.timeline?.hasTiming) }
    val ready = preview.takeIf { it.offsetMs == offset && it.timeline?.hasTiming == true }
    // 独立检查原文。用户在解析期间连点加减时，保留最新偏移，也不打断对原文的判断。
    LaunchedEffect(editor, editor?.applied, show) {
        if (editor?.applied == true) onDismiss()
        if (!show || hasTiming != null) return@LaunchedEffect
        val source = session.lyrics.withOffset(session.lyrics.offsetMs)
        if (source != null) preview = source
        hasTiming = source?.timeline?.hasTiming == true
    }
    LaunchedEffect(editor, show, hasTiming, offset) {
        if (!show || hasTiming != true || ready != null) return@LaunchedEffect
        if (offset != 0L) delay(120)
        val result = session.lyrics.withOffset(offset)
        if (result?.timeline?.hasTiming == true) preview = result
        else messages.show(failure, MessageKind.Error)
    }
    ActionBottomSheet(
        show = show, title = stringResource(R.string.offset_adjust_hint), scrollContent = false,
        enableNestedScroll = false, onDismissRequest = onDismiss,
        tools = {
            SheetActionBar(
                leading = {
                    if (hasTiming != false) {
                        PillButton(stringResource(R.string.audition_listen), { onListen(session) }, enabled = ready != null)
                    }
                },
                trailing = {
                    PillButton(stringResource(R.string.cancel), onDismiss)
                    if (hasTiming != false) {
                        PillButton(stringResource(R.string.apply_action), {
                            if (ready != null && !session.confirm(ready)) messages.show(changed, MessageKind.Error)
                            onDismiss()
                        }, enabled = ready != null, selected = true)
                    }
                },
            )
        },
    ) {
        if (hasTiming == false) {
            val explanation = if (preview.timeline?.hasLyrics == true) {
                stringResource(R.string.audition_no_timestamps)
            } else failure
            AppText(explanation, Modifier.padding(16.dp), tone = AppTextTone.Secondary)
            return@ActionBottomSheet
        }
        val text = preview.text
        val change: (Long) -> Unit = { session.manualOffset = it }
        if (LocalUiEngine.current == UiEngine.SALT) LyricsOffsetContentSalt(text, offset, change)
        else LyricsOffsetContentMiuix(text, offset, change)
    }
}
