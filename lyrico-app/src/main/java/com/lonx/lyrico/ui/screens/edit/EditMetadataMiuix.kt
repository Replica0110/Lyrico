@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.lonx.lyrico.ui.screens.edit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.pageScroll
import com.lonx.lyrico.ui.components.scaffold.scaffoldTopHorizontalPadding
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ProgressIndicatorColors
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun EditMetadataPageMiuix(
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
            EditMetadataLoadingIndicatorMiuix()
        }
        return
    }
    val topBarListState = rememberLazyListState()
    val topAppBarScrollBehavior = rememberPageScrollBehavior { topBarListState.canScrollBackward }
    Box(Modifier.fillMaxSize()) {
        PageScaffold(
            title = title,
            onBack = onBack,
            snackbarHost = snackbarHost,
            miuixTopBar = {
                MiuixTopAppBar(
                    title = title,
                    color = Color.Transparent,
                    defaultWindowInsetsPadding = false,
                    navigationIcon = {
                        MiuixTopBarIconButton(onClick = onBack) {
                            Icon(imageVector = LucideIcons.ArrowLeft, contentDescription = null)
                        }
                    },
                    actions = {
                        MiuixTopBarIconButton(onClick = onSave, enabled = !uiState.isSaving) {
                            if (uiState.isSaving) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            else Icon(imageVector = LucideIcons.Check, contentDescription = null)
                        }
                    },
                    scrollBehavior = topAppBarScrollBehavior,
                )
            },
        ) { paddingValues ->
            LazyColumn(
                state = topBarListState,
                modifier = Modifier.imePadding().pageScroll(topAppBarScrollBehavior),
                contentPadding = scaffoldTopHorizontalPadding(paddingValues),
            ) {
                fields {
                    ReplayGainHeaderMiuix(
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
private fun EditMetadataLoadingIndicatorMiuix() {
    CircularProgressIndicator()
}

@Composable
private fun ReplayGainHeaderMiuix(
    uiState: EditMetadataUiState,
    progress: Float?,
    onCalculate: () -> Unit,
    onCancel: () -> Unit,
) {
    Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.weight(1f).padding(start = 4.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                ReplayGainProgressMiuix(uiState.isReplayGainCalculating, progress)
            }
            Box(
                modifier = Modifier.clip(CircleShape)
                    .background(MiuixTheme.colorScheme.primary)
                    .clickable {
                        if (uiState.isReplayGainCalculating) onCancel() else onCalculate()
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(if (uiState.isReplayGainCalculating) R.string.replay_gain_calculate_in_progress else R.string.action_calculate_replay_gain),
                    fontSize = 11.sp,
                    color = MiuixTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
}

@Composable
internal fun LyricsOptionsActionMiuix(onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
    ) {
        Box(
            modifier = Modifier.clip(CircleShape).background(MiuixTheme.colorScheme.primary)
                .clickable { onClick() }.padding(horizontal = 10.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.action_lyrics_options),
                fontSize = 11.sp,
                color = MiuixTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun ReplayGainProgressMiuix(visible: Boolean, progress: Float?) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(
                progress = { progress ?: 0f },
                modifier = Modifier.size(20.dp),
                colors = ProgressIndicatorColors(
                    foregroundColor = MiuixTheme.colorScheme.primary,
                    disabledForegroundColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.2f),
                    backgroundColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.2f),
                ),
                strokeWidth = 2.5.dp,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${((progress ?: 0f) * 100).toInt()}%",
                fontSize = 12.sp,
                color = MiuixTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
internal fun rememberPosterMessageMiuix(snackbarHostState: SnackbarHostState): (String) -> Unit {
    val scope = rememberCoroutineScope()
    return remember(scope, snackbarHostState) {
        { text -> scope.launch { snackbarHostState.showSnackbar(text) } }
    }
}
