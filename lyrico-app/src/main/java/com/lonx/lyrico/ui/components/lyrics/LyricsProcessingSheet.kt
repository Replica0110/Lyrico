package com.lonx.lyrico.ui.components.lyrics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.lyrics.LyricsColumnMapping
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.LyricsOperation
import com.lonx.lyrico.data.lyrics.LyricsProcessingOptions
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.sheet.ActionBottomSheet
import com.lonx.lyrico.ui.components.sheet.LocalSheetHeaderPadding
import com.lonx.lyrico.ui.components.sheet.SheetConfirmActions
import com.lonx.lyrico.ui.components.sheet.rememberSheetValue
import com.lonx.lyrico.ui.lyrics.AnnotationDraft
import com.lonx.lyrico.ui.theme.LocalUiEngine

@Composable
fun LyricsActionButton(
    text: String,
    enabled: Boolean = true,
    primary: Boolean = false,
    onCard: Boolean = false,
    onClick: () -> Unit,
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> LyricsActionButtonSalt(
            text = text,
            enabled = enabled,
            primary = primary,
            onClick = onClick,
        )
        UiEngine.MIUIX -> LyricsActionButtonMiuix(
            text = text,
            enabled = enabled,
            primary = primary,
            onCard = onCard,
            onClick = onClick,
        )
    }
}

@Composable
fun LyricsHint(text: String, modifier: Modifier = Modifier) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> LyricsHintSalt(
            text = text,
            modifier = modifier,
        )
        UiEngine.MIUIX -> LyricsHintMiuix(
            text = text,
            modifier = modifier,
        )
    }
}

internal val organizationOperations = LyricsOperation.entries.filterNot { it == LyricsOperation.CONVERT }

/** Anchored menu shared by the metadata actions and selection toolbar. */
@Composable
fun LyricsOrganizationMenu(onSelect: (LyricsOperation) -> Unit, anchor: @Composable (() -> Unit) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    when (LocalUiEngine.current) {
        UiEngine.SALT -> LyricsOrganizationMenuSalt(
            onSelect = onSelect,
            anchor = anchor,
        )
        UiEngine.MIUIX -> LyricsOrganizationMenuMiuix(
            onSelect = onSelect,
            anchor = anchor,
            expanded = expanded,
            onExpandedChange = { expanded = it },
        )
    }
}

@Composable
fun LyricsChoice(
    label: String,
    items: List<String>,
    selected: Int,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    when (LocalUiEngine.current) {
        UiEngine.SALT -> LyricsChoiceSalt(
            label = label,
            items = items,
            selected = selected,
            modifier = modifier,
            onSelect = onSelect,
        )
        UiEngine.MIUIX -> LyricsChoiceMiuix(
            label = label,
            items = items,
            selected = selected,
            modifier = modifier,
            onSelect = onSelect,
            expanded = expanded,
            onExpandedChange = { expanded = it },
        )
    }
}

@Composable
fun LyricsColumnOrderSettings(
    twoColumnMapping: LyricsColumnMapping, threeColumnMapping: LyricsColumnMapping,
    onTwoColumnMapping: (LyricsColumnMapping) -> Unit, onThreeColumnMapping: (LyricsColumnMapping) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LyricsColumnCountSettings(2, twoColumnMapping, onTwoColumnMapping)
        LyricsColumnCountSettings(3, threeColumnMapping, onThreeColumnMapping)
    }
}

@Composable
private fun LyricsColumnCountSettings(
    count: Int, mapping: LyricsColumnMapping, onMapping: (LyricsColumnMapping) -> Unit
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> LyricsColumnCountSettingsSalt(
            count = count,
            mapping = mapping,
            onMapping = onMapping,
        )
        UiEngine.MIUIX -> LyricsColumnCountSettingsMiuix(
            count = count,
            mapping = mapping,
            onMapping = onMapping,
        )
    }
}

@Composable
fun LyricsConcurrency(value: Int, onChange: (Int) -> Unit, header: (@Composable () -> Unit)? = null) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> LyricsConcurrencySalt(
            value = value,
            onChange = onChange,
            header = header,
        )
        UiEngine.MIUIX -> LyricsConcurrencyMiuix(
            value = value,
            onChange = onChange,
            header = header,
        )
    }
}

@Composable
fun LyricsOperationContent(
    operation: LyricsOperation,
    targetFormat: LyricsFormat,
    onFormat: (LyricsFormat) -> Unit,
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> LyricsOperationContentSalt(
            operation = operation,
            targetFormat = targetFormat,
            onFormat = onFormat,
        )
        UiEngine.MIUIX -> LyricsOperationContentMiuix(
            operation = operation,
            targetFormat = targetFormat,
            onFormat = onFormat,
        )
    }
}

@Composable
internal fun LyricsProcessingSheet(
    show: Boolean,
    raw: String,
    operation: LyricsOperation,
    annotation: AnnotationDraft?,
    onDismiss: () -> Unit,
    onConfirm: (LyricsProcessingOptions) -> Unit,
) {
    var target by remember { mutableStateOf(LyricsFormat.PLAIN_LRC) }
    var twoColumnMapping by remember { mutableStateOf(LyricsColumnMapping.identity(2)) }
    var threeColumnMapping by remember { mutableStateOf(LyricsColumnMapping.identity(3)) }
    // Keep the content mounted while the sheet animates out. Reset only when opening.
    LaunchedEffect(show, raw, operation) {
        if (show) {
            target = LyricsFormat.PLAIN_LRC
            twoColumnMapping = LyricsColumnMapping.identity(2)
            threeColumnMapping = LyricsColumnMapping.identity(3)
        }
    }
    val displayed = rememberSheetValue(show, annotation)
    val canConfirm = raw.isNotBlank() && (operation != LyricsOperation.ANNOTATE || annotation?.canConfirm == true)
    val confirm = {
        val options = operation.processingOptions(target)
        onConfirm(
            options.copy(
                twoColumnMapping = twoColumnMapping,
                threeColumnMapping = threeColumnMapping,
                annotation = annotation?.options ?: options.annotation,
            )
        )
    }
    ActionBottomSheet(show = show, title = stringResource(operation.titleRes), onDismissRequest = onDismiss,
        scrollContent = false,
        footer = {
            SheetConfirmActions(
                cancelText = stringResource(R.string.cancel),
                confirmText = stringResource(R.string.confirm),
                onCancel = onDismiss,
                confirmEnabled = canConfirm,
                onConfirm = confirm,
            )
        },
        content = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(LocalSheetHeaderPadding.current)) {
                when (operation) {
                    LyricsOperation.SORT -> LyricsColumnOrderSettings(
                        twoColumnMapping, threeColumnMapping, { twoColumnMapping = it }, { threeColumnMapping = it },
                    )
                    LyricsOperation.ANNOTATE -> AnnotationOperationContent(displayed)
                    else -> LyricsOperationContent(operation, target) { target = it }
                }
            }
        })
}
