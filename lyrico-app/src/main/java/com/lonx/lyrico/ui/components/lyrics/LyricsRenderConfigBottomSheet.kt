package com.lonx.lyrico.ui.components.lyrics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.LyricsLineTrack
import com.lonx.lyrico.data.lyrics.LyricsRenderConfig
import com.lonx.lyrico.data.lyrics.visibleLyricsLineTracks
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.text.ConversionMode
import com.lonx.lyrico.ui.components.sheet.ActionBottomSheet
import com.lonx.lyrico.ui.theme.LocalUiEngine

@Composable
fun LyricsRenderConfigBottomSheet(
    show: Boolean,
    config: LyricsRenderConfig?,
    onDismissRequest: () -> Unit,
    onLyricFormatChange: (LyricsFormat) -> Unit,
    onRomaEnabledChange: (Boolean) -> Unit,
    onLineOrderChange: (List<LyricsLineTrack>) -> Unit,
    onTranslationEnabledChange: (Boolean) -> Unit,
    onOnlyTranslationIfAvailableChange: (Boolean) -> Unit,
    onRemoveEmptyLinesChange: (Boolean) -> Unit,
    onConversionModeChange: (ConversionMode) -> Unit
) {
    var showLineOrder by remember { mutableStateOf(false) }
    LaunchedEffect(show) {
        if (!show) showLineOrder = false
    }
    val context = LocalContext.current
    val visibleTracks = config?.let {
        visibleLyricsLineTracks(it.showRomanization || it.annotation.enabled, it.showTranslation, it.onlyTranslationIfAvailable)
    }.orEmpty()
    val lineOrderSummary = config?.normalizedLineOrder.orEmpty()
        .filter { it in visibleTracks }
        .joinToString(" / ") { context.getString(it.labelRes) }
    ActionBottomSheet(
        show = showLineOrder && show,
        title = stringResource(R.string.lyric_line_order),
        onDismissRequest = { showLineOrder = false },
        scrollContent = false,
        contentHandlesBottomInsets = true,
        content = {
            config?.let { lyricConfig ->
                LyricsLineOrderBottomSheetContent(
                    lineOrder = lyricConfig.normalizedLineOrder,
                    visibleTracks = visibleTracks,
                    onLineOrderChange = onLineOrderChange,
                )
            }
        },
    )
    when (LocalUiEngine.current) {
        UiEngine.SALT -> LyricsRenderConfigBottomSheetSalt(
            show = show,
            config = config,
            onDismissRequest = onDismissRequest,
            onLyricFormatChange = onLyricFormatChange,
            onRomaEnabledChange = onRomaEnabledChange,
            onTranslationEnabledChange = onTranslationEnabledChange,
            onOnlyTranslationIfAvailableChange = onOnlyTranslationIfAvailableChange,
            onRemoveEmptyLinesChange = onRemoveEmptyLinesChange,
            onConversionModeChange = onConversionModeChange,
            lineOrderSummary = lineOrderSummary,
            showLineOrder = showLineOrder,
            onShowLineOrder = { showLineOrder = true },
        )
        UiEngine.MIUIX -> LyricsRenderConfigBottomSheetMiuix(
            show = show,
            config = config,
            onDismissRequest = onDismissRequest,
            onLyricFormatChange = onLyricFormatChange,
            onRomaEnabledChange = onRomaEnabledChange,
            onTranslationEnabledChange = onTranslationEnabledChange,
            onOnlyTranslationIfAvailableChange = onOnlyTranslationIfAvailableChange,
            onRemoveEmptyLinesChange = onRemoveEmptyLinesChange,
            onConversionModeChange = onConversionModeChange,
            lineOrderSummary = lineOrderSummary,
            showLineOrder = showLineOrder,
            onShowLineOrder = { showLineOrder = true },
        )
    }
}
