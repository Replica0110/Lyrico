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
import com.lonx.lyrico.ui.components.sheet.rememberSheetValue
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
            val display = rememberSheetValue(show, state)
            SheetProgressAction(
                running = display.isRunning,
                onAbort = onCancel,
                onClose = {
                    if (display.permissionIntentSender != null) onGrantPermission() else onDismissRequest()
                },
                label = stringResource(
                    when {
                        display.isRunning -> R.string.action_abort
                        display.permissionIntentSender != null -> R.string.action_grant_permission
                        display.message != null -> R.string.action_done
                        else -> R.string.action_close
                    }
                ),
            )
        },
    ) {
        val display = rememberSheetValue(show, state)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            display.message?.let { message ->
                Text(text = message, style = SaltTheme.textStyles.main, color = SaltTheme.colors.subText)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = display.activeSong ?: title,
                    style = SaltTheme.textStyles.sub,
                    color = SaltTheme.colors.subText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${(display.progress * 100).toInt()}%",
                    style = SaltTheme.textStyles.main,
                    color = SaltTheme.colors.text,
                    textAlign = TextAlign.End,
                )
            }
            AppLinearProgressIndicator(progress = display.progress, modifier = Modifier.fillMaxWidth())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = stringResource(R.string.label_artist_poster_write_count, display.done, display.total),
                    style = SaltTheme.textStyles.main,
                    color = SaltTheme.colors.text,
                )
                if (display.failures.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.label_artist_poster_write_failed, display.failures.size),
                        style = SaltTheme.textStyles.main,
                        color = SaltTheme.colors.error,
                    )
                }
            }
        }
    }
}
