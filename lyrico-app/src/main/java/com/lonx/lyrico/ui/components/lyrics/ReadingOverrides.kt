@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.lyrics

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.phonetics.PhoneticLanguage
import com.lonx.lyrico.ui.components.ChipGrid
import com.lonx.lyrico.ui.components.ManagedChip
import com.lonx.lyrico.ui.components.dialog.DialogWithValue
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.dialog.dialogInputFocusModifier
import com.lonx.lyrico.ui.components.input.SaltTextInput
import com.lonx.lyrico.ui.components.text.AppText
import com.lonx.lyrico.ui.components.text.AppTextTone
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.RoundedColumn
import top.yukonga.miuix.kmp.basic.TextField

@Composable
internal fun ReadingOverrides(
    language: PhoneticLanguage,
    readings: Map<String, String>,
    songOnly: Boolean,
    onChange: (Map<String, String>) -> Unit,
    addButton: @Composable (() -> Unit) -> Unit,
) {
    var editing by rememberSaveable(language) { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable(language) { mutableStateOf<String?>(null) }
    addButton { editing = "" }
    if (readings.isNotEmpty()) {
        ChipGrid(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            readings.forEach { (word, reading) ->
                ManagedChip(
                    text = stringResource(R.string.annotation_reading_pair, word, reading),
                    onClick = { editing = word },
                    onDelete = { deleting = word },
                )
            }
        }
    }
    DialogWithValue(editing) { original, show, finish ->
        ReadingDialog(
            show = show,
            language = language,
            word = original,
            entries = readings,
            songOnly = songOnly,
            onDismiss = { editing = null },
            onDismissFinished = finish,
            onSave = { word, reading -> onChange(readings - original + (word to reading)) },
        )
    }
    DialogWithValue(deleting) { word, show, finish ->
        YesNoDialog(
            show = show,
            title = stringResource(R.string.annotation_delete_reading),
            summary = word,
            confirmText = stringResource(R.string.common_delete),
            onDismissRequest = { deleting = null },
            onDismissFinished = finish,
            onConfirm = { if (show) onChange(readings - word) },
        )
    }
}

@Composable
private fun ReadingDialog(
    show: Boolean,
    language: PhoneticLanguage,
    word: String,
    entries: Map<String, String>,
    songOnly: Boolean,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    val japanese = language == PhoneticLanguage.JAPANESE
    val wordState = rememberTextFieldState(initialText = word)
    val readingState = rememberTextFieldState(initialText = entries[word].orEmpty())
    val surface = wordState.text.toString().trim()
    // A saved entry can appear in the list while its editor is still leaving.
    var saved by remember { mutableStateOf(false) }
    val duplicate = !saved && surface != word && surface in entries
    val reading = normalizeReading(language, surface, readingState.text.toString())
    YesNoDialog(
        show = show,
        title = stringResource(if (word.isEmpty()) R.string.annotation_add_reading else R.string.annotation_edit_reading),
        summary = stringResource(if (songOnly) R.string.annotation_song_only else R.string.annotation_global),
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
        confirmEnabled = !duplicate && reading != null,
        onConfirm = {
            if (show && !saved && !duplicate && reading != null) {
                saved = true
                onSave(surface, reading)
            }
        },
        content = {
            ReadingField(wordState, stringResource(R.string.annotation_word), dialogInputFocusModifier(wordState, show))
            Spacer(Modifier.height(12.dp))
            ReadingField(readingState, stringResource(if (japanese) R.string.annotation_kana else R.string.annotation_jyutping))
            Spacer(Modifier.height(8.dp))
            AppText(
                text = stringResource(
                    when {
                        duplicate -> R.string.duplicate_item
                        japanese -> R.string.annotation_kana_hint
                        else -> R.string.annotation_jyutping_hint
                    }
                ),
                tone = AppTextTone.Secondary,
            )
        },
    )
}

@Composable
private fun ReadingField(state: TextFieldState, label: String, modifier: Modifier = Modifier) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> RoundedColumn(paddingValues = PaddingValues(0.dp)) {
            SaltTextInput(state = state, hint = label, modifier = modifier)
        }
        UiEngine.MIUIX -> TextField(
            state = state,
            label = label,
            useLabelAsPlaceholder = true,
            lineLimits = TextFieldLineLimits.SingleLine,
            modifier = modifier.fillMaxWidth(),
        )
    }
}

private val kana = Regex("[ぁ-ゖァ-ヺー]+")
private val jyutping = Regex("[a-z]+[1-6]")
private val spaces = Regex("\\s+")

internal fun normalizeReading(language: PhoneticLanguage, word: String, input: String): String? {
    if (word.isBlank()) return null
    return when (language) {
        PhoneticLanguage.JAPANESE -> input.trim().takeIf(kana::matches)
        PhoneticLanguage.CANTONESE -> {
            val syllables = input.trim().lowercase().split(spaces)
            if (syllables.size != word.codePointCount(0, word.length) || !syllables.all(jyutping::matches)) return null
            syllables.joinToString(" ")
        }
    }
}
