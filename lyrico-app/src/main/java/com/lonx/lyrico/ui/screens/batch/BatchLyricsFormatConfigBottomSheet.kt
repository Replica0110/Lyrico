package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.lyrics.AnnotationOptions
import com.lonx.lyrico.data.lyrics.LyricsColumnMapping
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.LyricsOperation
import com.lonx.lyrico.ui.components.lyrics.AnnotationOperationContent
import com.lonx.lyrico.ui.components.lyrics.LyricsColumnOrderSettings
import com.lonx.lyrico.ui.components.lyrics.LyricsConcurrency
import com.lonx.lyrico.ui.components.lyrics.LyricsOperationContent
import com.lonx.lyrico.ui.components.sheet.ActionBottomSheet
import com.lonx.lyrico.ui.components.sheet.LocalSheetHeaderPadding
import com.lonx.lyrico.ui.components.sheet.SheetConfirmActions
import com.lonx.lyrico.ui.components.sheet.rememberSheetValue
import com.lonx.lyrico.ui.lyrics.AnnotationDraft


@Composable
internal fun BatchLyricsFormatConfigBottomSheet(
    state: BatchLyricsFormatUiState,
    annotation: AnnotationDraft?,
    onDismiss: () -> Unit,
    onFormat: (LyricsFormat) -> Unit,
    onConcurrency: (Int) -> Unit,
    onTwoColumnMapping: (LyricsColumnMapping) -> Unit,
    onThreeColumnMapping: (LyricsColumnMapping) -> Unit,
    onConfirm: (AnnotationOptions) -> Unit,
) {
    val displayed = rememberSheetValue(state.showConfigDialog, annotation)
    ActionBottomSheet(
        scrollContent = false,
        footer = {
            SheetConfirmActions(
                cancelText = stringResource(R.string.cancel),
                confirmText = stringResource(R.string.lyrics_process_action),
                onCancel = onDismiss,
                confirmEnabled = state.operation != LyricsOperation.ANNOTATE || annotation?.canConfirm == true,
                onConfirm = { onConfirm(annotation?.options ?: AnnotationOptions()) },
            )
        },
        show = state.showConfigDialog,
        title = stringResource(state.operation.titleRes),
        onDismissRequest = onDismiss,
        content = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(LocalSheetHeaderPadding.current)
            ) {
                when (state.operation) {
                    LyricsOperation.SORT -> LyricsColumnOrderSettings(
                        state.twoColumnMapping, state.threeColumnMapping, onTwoColumnMapping, onThreeColumnMapping,
                    )
                    LyricsOperation.ANNOTATE -> AnnotationOperationContent(displayed)
                    else -> LyricsOperationContent(state.operation, state.targetFormat ?: LyricsFormat.PLAIN_LRC, onFormat)
                }
                LyricsConcurrency(state.concurrency, onConcurrency)
            }
        }
    )
}
