package com.lonx.lyrico.ui.screens.album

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
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun AlbumReplayGainProgressBottomSheetMiuix(
    uiState: AlbumActionsUiState,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
    onAbort: () -> Unit
) {
    ActionBottomSheet(
        show = uiState.showAlbumReplayGainProgressDialog,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        allowDismiss = !uiState.isCalculatingAlbumReplayGain,
        title = uiState.albumName,
        groupContent = true,
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val progress = uiState.albumReplayGainProgress ?: 0f
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val statusText = when {
                        uiState.isCalculatingAlbumReplayGain -> stringResource(R.string.album_replay_gain_calculating)
                        else -> stringResource(
                            R.string.batch_replay_gain_total_time,
                            uiState.albumReplayGainTotalTimeMillis / 1000.0
                        )
                    }
                    Text(
                        text = statusText,
                        style = MiuixTheme.textStyles.subtitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = "${(progress * 100).toInt()}%",
                        style = MiuixTheme.textStyles.main,
                        textAlign = TextAlign.End
                    )
                }

                AppLinearProgressIndicator(
                    progress = progress,
                    modifier = Modifier.fillMaxWidth()
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(
                                R.string.batch_replay_gain_success,
                                uiState.albumReplayGainWrittenCount
                            ),
                            style = MiuixTheme.textStyles.main
                        )
                        Text(
                            text = "${uiState.albumReplayGainWrittenCount} / ${uiState.albumReplayGainSongCount}",
                            style = MiuixTheme.textStyles.main,
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        },
        footer = {
            val actionLabel = if (uiState.isCalculatingAlbumReplayGain) {
                stringResource(R.string.action_abort)
            } else {
                stringResource(R.string.action_close)
            }
            val onAction = {
                if (uiState.isCalculatingAlbumReplayGain) onAbort() else onDismissRequest()
            }
            TextButton(
                text = actionLabel,
                onClick = onAction,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
        }
    )
}
