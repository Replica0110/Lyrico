@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.edit

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.button.PillButtonSize
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text

@Composable
internal fun EditMetadataPageSalt(
    title: String,
    uiState: EditMetadataUiState,
    onBack: () -> Unit,
    onSave: () -> Unit,
    snackbarHost: @Composable () -> Unit,
    fields: LazyListScope.(@Composable () -> Unit) -> Unit,
    onCalculateReplayGain: () -> Unit,
    onCancelReplayGain: () -> Unit,
    searchFab: @Composable BoxScope.() -> Unit,
    fab: @Composable BoxScope.() -> Unit,
) {
    if (uiState.editingTagData == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EditMetadataLoadingIndicatorSalt()
        }
        return
    }
    Box(Modifier.fillMaxSize()) {
        PageScaffold(
            title = title,
            onBack = onBack,
            actions = {
                if (uiState.isSaving) androidx.compose.material3.CircularProgressIndicator(
                    modifier = Modifier.size(24.dp), color = SaltTheme.colors.highlight,
                ) else SaltIconButton(LucideIcons.Check, stringResource(R.string.confirm), onSave)
            },
            snackbarHost = snackbarHost,
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = scaffoldContentPadding(paddingValues, bottomExtra = 132.dp),
            ) {
                fields {
                    ReplayGainHeaderSalt(
                        uiState, uiState.replayGainCalculateProgress,
                        onCalculateReplayGain, onCancelReplayGain,
                    )
                }
            }
        }
        searchFab()
        fab()
    }
}

@Composable
private fun EditMetadataLoadingIndicatorSalt() {
    androidx.compose.material3.CircularProgressIndicator(color = SaltTheme.colors.highlight)
}

@Composable
private fun ReplayGainHeaderSalt(
    uiState: EditMetadataUiState,
    progress: Float?,
    onCalculate: () -> Unit,
    onCancel: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            ReplayGainProgressSalt(uiState.isReplayGainCalculating, progress)
        }
        PillButton(
            text = stringResource(if (uiState.isReplayGainCalculating) R.string.replay_gain_calculate_in_progress else R.string.action_calculate_replay_gain),
            onClick = { if (uiState.isReplayGainCalculating) onCancel() else onCalculate() },
            colors = PillButtonDefaults.colors(
                containerColor = SaltTheme.colors.highlight,
                contentColor = SaltTheme.colors.onHighlight,
            ),
            style = PillButtonDefaults.style(PillButtonSize.Small),
        )
    }
}

@Composable
internal fun LyricsOptionsActionSalt(onClick: () -> Unit) {
    SaltIconButton(
        LucideIcons.EllipsisVertical,
        stringResource(R.string.action_lyrics_options),
        onClick,
        size = 32.dp,
        iconSize = 20.dp,
    )
}

@Composable
private fun ReplayGainProgressSalt(visible: Boolean, progress: Float?) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.CircularProgressIndicator(
                progress = { progress ?: 0f },
                modifier = Modifier.size(20.dp),
                color = SaltTheme.colors.highlight,
                strokeWidth = 2.5.dp,
                trackColor = SaltTheme.colors.highlight.copy(alpha = 0.2f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "${((progress ?: 0f) * 100).toInt()}%",
                style = SaltTheme.textStyles.sub,
                color = SaltTheme.colors.highlight,
            )
        }
    }
}

@Composable
internal fun rememberPosterMessageSalt(): (String) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { text -> Toast.makeText(context, text, Toast.LENGTH_SHORT).show() }
    }
}
