package com.lonx.lyrico.ui.screens.artist.poster

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.progress.AppLinearProgressIndicator
import com.lonx.lyrico.ui.components.sheet.ActionBottomSheet
import com.lonx.lyrico.ui.components.sheet.SheetProgressAction
import com.lonx.lyrico.ui.screens.artist.ArtistPosterEmbedUiState
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text


@Composable
internal fun ArtistPosterProgressSheetSalt(
    state: ArtistPosterEmbedUiState,
    show: Boolean,
    title: String,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
    onCancel: () -> Unit,
    onGrantPermission: () -> Unit,
) {
    ActionBottomSheet(
        show = show,
        title = title,
        enableNestedScroll = false,
        allowDismiss = !state.isRunning,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        groupContent = true,
        saltFooter = {
            SheetProgressAction(
                running = state.isRunning,
                onAbort = onCancel,
                onClose = {
                    if (state.permissionIntentSender != null) onGrantPermission() else onDismissRequest()
                },
                label = stringResource(
                    when {
                        state.isRunning -> R.string.action_abort
                        state.permissionIntentSender != null -> R.string.action_grant_permission
                        state.message != null -> R.string.action_done
                        else -> R.string.action_close
                    }
                ),
            )
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.message?.let { message ->
                Text(text = message, style = SaltTheme.textStyles.main, color = SaltTheme.colors.subText)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = state.activeSong ?: title,
                    style = SaltTheme.textStyles.sub,
                    color = SaltTheme.colors.subText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${(state.progress * 100).toInt()}%",
                    style = SaltTheme.textStyles.main,
                    color = SaltTheme.colors.text,
                    textAlign = TextAlign.End,
                )
            }
            AppLinearProgressIndicator(progress = state.progress, modifier = Modifier.fillMaxWidth())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = stringResource(R.string.label_artist_poster_write_count, state.done, state.total),
                    style = SaltTheme.textStyles.main,
                    color = SaltTheme.colors.text,
                )
                if (state.failures.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.label_artist_poster_write_failed, state.failures.size),
                        style = SaltTheme.textStyles.main,
                        color = SaltTheme.colors.error,
                    )
                }
            }
        }
    }
}
