package com.lonx.lyrico.ui.screens.artist.poster

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.progress.AppLinearProgressIndicator
import com.lonx.lyrico.ui.components.sheet.ActionBottomSheet
import com.lonx.lyrico.ui.screens.artist.ArtistPosterEmbedUiState
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun ArtistPosterProgressSheetMiuix(
    uiState: ArtistPosterEmbedUiState,
    show: Boolean,
    title: String,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
    onCancel: () -> Unit,
    onGrantPermission: () -> Unit,
) {
    val state by rememberUpdatedState(uiState)
    ActionBottomSheet(
        show = show,
        title = title,
        enableNestedScroll = false,
        allowDismiss = !uiState.isRunning,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        footer = {
            val actionLabel = when {
                state.isRunning -> stringResource(R.string.action_abort)
                state.permissionIntentSender != null -> stringResource(R.string.action_grant_permission)
                state.message != null -> stringResource(R.string.action_done)
                else -> stringResource(R.string.action_close)
            }
            val onAction = {
                when {
                    state.isRunning -> onCancel()
                    state.permissionIntentSender != null -> onGrantPermission()
                    else -> onDismissRequest()
                }
            }
            TextButton(
                text = actionLabel,
                onClick = onAction,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.message?.let { message ->
                Text(text = message, style = MiuixTheme.textStyles.main, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = state.activeSong ?: title,
                    style = MiuixTheme.textStyles.subtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${(state.progress * 100).toInt()}%",
                    style = MiuixTheme.textStyles.main,
                    textAlign = TextAlign.End,
                )
            }
            AppLinearProgressIndicator(progress = state.progress, modifier = Modifier.fillMaxWidth())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = stringResource(R.string.label_artist_poster_write_count, state.done, state.total),
                    style = MiuixTheme.textStyles.main,
                )
                if (state.failures.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.label_artist_poster_write_failed, state.failures.size),
                        style = MiuixTheme.textStyles.main,
                        color = MiuixTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}
