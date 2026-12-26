package com.lonx.lyrico.ui.screens.settings.editing

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.visibleLyricsLineTracks
import com.lonx.lyrico.data.settings.ReplayGainPeakMode
import com.lonx.lyrico.data.text.ConversionMode
import com.lonx.lyrico.ui.components.lyrics.LyricsLineOrderBottomSheetContent
import com.lonx.lyrico.ui.components.sheet.ActionBottomSheet
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.screens.settings.SettingsCategoryPage
import com.lonx.lyrico.ui.screens.settings.SettingsSection
import com.lonx.lyrico.ui.screens.settings.SettingsValueDialog
import com.lonx.lyrico.ui.screens.settings.artistSeparators
import com.lonx.lyrico.ui.screens.settings.formatLoudnessNumber
import com.lonx.lyrico.ui.screens.settings.loudnessPresets
import com.lonx.lyrico.ui.screens.settings.settingsViewModelWithEvents
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

@Composable
@Destination<RootGraph>(route = "settings_editing")
fun TagEditingSettingsScreen(navigator: DestinationsNavigator, target: String? = null) {
    val settingsViewModel = settingsViewModelWithEvents()
    val settingsUiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lyricFormat = settingsUiState.lyricFormat
    val selectedLyricFormatIndex = LyricsFormat.entries.indexOf(lyricFormat).coerceAtLeast(0)
    val romaEnabled = settingsUiState.romaEnabled
    val translationEnabled = settingsUiState.translationEnabled
    val onlyTranslationIfAvailable = settingsUiState.onlyTranslationIfAvailable
    val removeEmptyLines = settingsUiState.removeEmptyLines
    val conversionMode = settingsUiState.conversionMode
    val selectedConversionModeIndex = ConversionMode.entries.indexOf(conversionMode).coerceAtLeast(0)
    var showLyricLineOrderSheet by remember { mutableStateOf(false) }
    val visibleTracks = visibleLyricsLineTracks(
        romaEnabled || settingsUiState.automaticReadings, translationEnabled, onlyTranslationIfAvailable,
    )
    val lineOrderSummary = settingsUiState.lyricLineOrder.filter { it in visibleTracks }
        .joinToString(" / ") { context.getString(it.labelRes) }
    val artistSeparator = settingsUiState.separator
    val selectedArtistSeparatorIndex = artistSeparators.indexOf(artistSeparator).coerceAtLeast(0)
    val loudnessTitle = stringResource(Setting.Loudness.title)
    val loudness = settingsUiState.replayGainTargetLoudness
    val presetIndex = loudnessPresets.indexOf(loudness)
    val customLoudness = if (presetIndex < 0) formatLoudnessNumber(loudness) else null
    var showLoudnessDialog by rememberSaveable { mutableStateOf(false) }
    val selectedReplayGainPeakModeIndex = ReplayGainPeakMode.entries.indexOf(settingsUiState.replayGainPeakMode).coerceAtLeast(0)

    SettingsCategoryPage(Setting.Editing, target, navigator, settingsUiState) {
        section(SettingsSection.Fields) {
            Link(Setting.EditFields, navigator)
            Choice(
                Setting.ArtistSeparator,
                selectedIndex = selectedArtistSeparatorIndex,
                onSelectedIndexChange = { index ->
                    settingsViewModel.setSeparator(artistSeparators[index])
                }
            )
        }
        section(SettingsSection.Lyrics) {
            Choice(
                Setting.LyricMode,
                selectedIndex = selectedLyricFormatIndex,
                onSelectedIndexChange = { index ->
                    settingsViewModel.setLyricFormat(LyricsFormat.entries[index])
                }
            )
            Toggle(
                Setting.Roma,
                checked = romaEnabled,
                onCheckedChange = { settingsViewModel.setRomaEnabled(it) }
            )
            Link(Setting.Annotation, navigator)
            Toggle(
                Setting.Translation,
                checked = translationEnabled,
                onCheckedChange = { settingsViewModel.setTranslationEnabled(it) }
            )
            AnimatedVisibility(visible = translationEnabled) {
                Toggle(
                    Setting.OnlyTranslation,
                    enabled = translationEnabled,
                    checked = onlyTranslationIfAvailable,
                    onCheckedChange = { settingsViewModel.setOnlyTranslationIfAvailable(it) }
                )
            }
            Action(
                Setting.LineOrder,
                summary = lineOrderSummary,
                onClick = { showLyricLineOrderSheet = true },
                holdDownState = showLyricLineOrderSheet,
            )
        }
        section(SettingsSection.Processing) {
            Choice(
                Setting.Conversion,
                selectedIndex = selectedConversionModeIndex,
                onSelectedIndexChange = {
                    settingsViewModel.setConversionMode(ConversionMode.entries[it])
                },
            )
            Link(Setting.Cleanup, navigator)
            Toggle(
                Setting.RemoveEmpty,
                checked = removeEmptyLines,
                onCheckedChange = { settingsViewModel.setRemoveEmptyLines(it) }
            )
        }
        section(SettingsSection.Loudness) {
            Choice(
                Setting.Loudness,
                valueText = customLoudness?.let { stringResource(R.string.replay_gain_target_value, it) },
                selectedIndex = if (presetIndex < 0) loudnessPresets.size else presetIndex,
                onSelectedIndexChange = { index ->
                    if (index == loudnessPresets.size) showLoudnessDialog = true
                    else settingsViewModel.setReplayGainTargetLoudness(loudnessPresets[index])
                },
            )
            Choice(
                Setting.PeakMode,
                selectedIndex = selectedReplayGainPeakModeIndex,
                onSelectedIndexChange = { index ->
                    settingsViewModel.setReplayGainPeakMode(
                        ReplayGainPeakMode.entries[index]
                    )
                }
            )
        }
    }
    ActionBottomSheet(
        show = showLyricLineOrderSheet,
        title = stringResource(Setting.LineOrder.title),
        onDismissRequest = { showLyricLineOrderSheet = false },
        scrollContent = false,
        content = {
            LyricsLineOrderBottomSheetContent(
                lineOrder = settingsUiState.lyricLineOrder,
                visibleTracks = visibleTracks,
                onLineOrderChange = settingsViewModel::setLyricLineOrder,
            )
        },
    )
    if (showLoudnessDialog) {
        SettingsValueDialog(
            title = loudnessTitle,
            initialValue = customLoudness.orEmpty(),
            hint = stringResource(R.string.replay_gain_target_custom_hint),
            invalidMessage = stringResource(R.string.replay_gain_target_invalid),
            keyboardType = KeyboardType.DecimalSigned,
            parseValue = { value -> value.replace(',', '.').toDoubleOrNull()?.takeIf { it in -60.0..0.0 } },
            onDismiss = { showLoudnessDialog = false },
            onSave = { value ->
                settingsViewModel.setReplayGainTargetLoudness(value)
                showLoudnessDialog = false
            },
        )
    }
}
