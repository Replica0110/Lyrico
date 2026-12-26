package com.lonx.lyrico.ui.screens.album

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.UiMessage
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.components.message.TopMessage
import com.lonx.lyrico.ui.components.message.diagnosticMessage

@Composable
internal fun AlbumActionMessages(viewModel: AlbumActionsViewModel) {
    val context = LocalContext.current
    val messages = LocalTopMessages.current
    LaunchedEffect(viewModel, context, messages) {
        viewModel.events.collect { message ->
            val text = message.asString(context) ?: return@collect
            when ((message as? UiMessage.StringResource)?.resId) {
                R.string.album_delete_success -> {
                    val (deleted, total) = message.args
                    val kind = when (deleted) {
                        0 -> MessageKind.Error
                        total -> MessageKind.Success
                        else -> MessageKind.Info
                    }
                    messages.show(TopMessage(
                        text = text,
                        kind = kind,
                        icon = if (kind == MessageKind.Info) LucideIcons.Info else LucideIcons.Trash,
                        durationMillis = 4500L,
                    ))
                }
                R.string.album_replay_gain_success -> messages.show(text, MessageKind.Success)
                R.string.replay_gain_calculate_cancelled -> messages.show(text)
                R.string.replay_gain_no_songs -> messages.hint(text)
                R.string.album_replay_gain_write_permission_required ->
                    messages.hint(text, LucideIcons.KeyRound, durationMillis = 5000L)
                else -> messages.show(diagnosticMessage(text))
            }
        }
    }
}
