@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.diagnostics

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.UiMessage
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.components.message.diagnosticMessage
import com.lonx.lyrico.ui.components.sheet.ActionBottomSheet
import com.lonx.lyrico.ui.components.sheet.rememberSheetValue
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.screens.settings.SettingsCategoryPage
import com.lonx.lyrico.ui.screens.settings.SettingsSection
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.delay
import org.koin.androidx.compose.koinViewModel
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme


private enum class RecordingConfirmation { RESTART, CLEAR }

@Composable
@Destination<RootGraph>(route = "problem_reproduction")
fun ProblemReproductionScreen(navigator: DestinationsNavigator, target: String? = null) {
    val viewModel: ProblemReproductionViewModel = koinViewModel()
    val recording by viewModel.recording.collectAsStateWithLifecycle()
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val messages = LocalTopMessages.current
    var pendingExportSession by rememberSaveable { mutableLongStateOf(0L) }
    var confirmation by remember { mutableStateOf<RecordingConfirmation?>(null) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        uri?.let { viewModel.export(it, pendingExportSession) }
        pendingExportSession = 0L
    }

    LaunchedEffect(recording.active, recording.startedAt) {
        while (recording.active) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            val text = message.asString(context) ?: return@collect
            when ((message as? UiMessage.StringResource)?.resId) {
                R.string.reproduction_export_success -> messages.show(text, MessageKind.Success)
                R.string.reproduction_unavailable -> messages.hint(text)
                else -> messages.show(diagnosticMessage(text))
            }
        }
    }
    LaunchedEffect(viewModel, context) {
        viewModel.shareIntents.collect { intent ->
            try {
                context.startActivity(Intent.createChooser(intent, null))
            } catch (error: Exception) {
                messages.show(diagnosticMessage(context.getString(
                    R.string.reproduction_report_failed, error.message ?: error.javaClass.simpleName,
                )))
            }
        }
    }
    val elapsedSeconds = ((recording.finishedAt ?: now) - recording.startedAt).coerceAtLeast(0) / 1000
    val elapsed = String.format(LocalLocale.current.platformLocale, "%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60)
    val hasRecording = recording.startedAt != 0L
    val canUseReport = hasRecording && !ui.preparingReport
    val canShareReport = canUseReport && recording.count > 0
    val canClear = canUseReport && !recording.active

    SettingsCategoryPage(Setting.Reproduction, target, navigator) {
        section(SettingsSection.Recording) {
            Action(
                Setting.Record,
                title = stringResource(if (recording.active) R.string.log_recording_stop else Setting.Record.title),
                summary = when {
                    recording.active -> stringResource(R.string.reproduction_elapsed, elapsed)
                    recording.limitReached -> stringResource(R.string.log_recording_limit, recording.count)
                    recording.startedAt != 0L -> stringResource(R.string.reproduction_stopped, elapsed)
                    else -> stringResource(R.string.reproduction_start_hint)
                },
                enabled = !ui.preparingReport,
                onClick = {
                    if (!ui.preparingReport) when {
                        recording.active -> viewModel.stop()
                        recording.startedAt != 0L -> confirmation = RecordingConfirmation.RESTART
                        else -> viewModel.start()
                    }
                },
            )
        }
        section(SettingsSection.Report) {
            Action(
                Setting.PreviewReport,
                summary = when {
                    !hasRecording -> stringResource(R.string.reproduction_empty)
                    ui.preparingReport -> stringResource(R.string.reproduction_preparing)
                    else -> stringResource(
                        R.string.reproduction_counts, recording.count, recording.warningCount, recording.errorCount, recording.omittedCount,
                    )
                },
                enabled = canUseReport,
                onClick = viewModel::preview,
            )
            Action(
                Setting.ShareReport,
                enabled = canShareReport,
                onClick = viewModel::share,
            )
            Action(
                Setting.ExportReport,
                enabled = canShareReport,
                onClick = {
                    if (canShareReport) {
                        viewModel.stop()
                        pendingExportSession = recording.startedAt
                        exportLauncher.launch("lyrico_recording_${pendingExportSession}.log")
                    }
                },
            )
            Action(
                Setting.ClearReport,
                enabled = canClear,
                onClick = { if (canClear) confirmation = RecordingConfirmation.CLEAR },
            )
        }
    }

    YesNoDialog(
        show = confirmation != null,
        title = stringResource(if (confirmation == RecordingConfirmation.RESTART) R.string.reproduction_restart else R.string.reproduction_clear),
        summary = stringResource(R.string.reproduction_replace_warning),
        onDismissRequest = { confirmation = null },
        onConfirm = {
            val action = confirmation
            confirmation = null
            when (action) {
                RecordingConfirmation.RESTART -> viewModel.start()
                RecordingConfirmation.CLEAR -> viewModel.clear()
                null -> Unit
            }
        },
    )
    ActionBottomSheet(
        show = ui.preview != null,
        title = stringResource(R.string.reproduction_preview),
        onDismissRequest = viewModel::dismissPreview,
        content = {
            val preview = rememberSheetValue(ui.preview != null, ui.preview)
            val truncated = rememberSheetValue(ui.preview != null, ui.previewTruncated)
            if (truncated) ReproductionText(
                stringResource(R.string.reproduction_preview_truncated), Modifier.padding(16.dp),
            )
            SelectionContainer {
                ReproductionText(preview.orEmpty(), Modifier.padding(16.dp), monospace = true)
            }
        },
    )
}

@Composable
private fun ReproductionText(text: String, modifier: Modifier, monospace: Boolean = false) {
    val family = if (monospace) FontFamily.Monospace else FontFamily.Default
    if (LocalUiEngine.current == UiEngine.SALT) {
        Text(
            text = text,
            modifier = modifier,
            fontFamily = family,
            style = SaltTheme.textStyles.sub,
            color = SaltTheme.colors.subText,
        )
    } else {
        MiuixText(
            text = text,
            modifier = modifier,
            fontFamily = family,
            fontSize = MiuixTheme.textStyles.body2.fontSize,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}
