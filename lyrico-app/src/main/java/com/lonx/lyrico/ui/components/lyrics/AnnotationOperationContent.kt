@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.lyrics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.lyrics.AnnotationLanguage
import com.lonx.lyrico.data.lyrics.AnnotationOutput
import com.lonx.lyrico.data.lyrics.AnnotationPolicy
import com.lonx.lyrico.data.lyrics.JapaneseReading
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.phonetics.PhoneticLanguage
import com.lonx.lyrico.ui.components.input.MiuixDropdownPreference
import com.lonx.lyrico.ui.components.input.SaltDropdownRow
import com.lonx.lyrico.ui.components.sheet.ItemMenuAction
import com.lonx.lyrico.ui.lyrics.AnnotationDraft
import com.lonx.lyrico.ui.lyrics.annotationLanguages
import com.lonx.lyrico.ui.lyrics.annotationOutputs
import com.lonx.lyrico.ui.lyrics.annotationPolicies
import com.lonx.lyrico.ui.lyrics.japaneseReadings
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.RoundedColumn
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun AnnotationOperationContent(draft: AnnotationDraft?) {
    if (draft == null || draft.error != null) {
        LyricsHint(stringResource(draft?.error ?: R.string.annotation_working))
        return
    }
    val language = draft.language
    val resources = LocalResources.current
    val auto = draft.options.language == AnnotationLanguage.AUTO
    val languageHint = when {
        !auto -> null
        language != null -> stringResource(R.string.annotation_detected, stringResource(language.title))
        draft.singleSong -> stringResource(R.string.annotation_choose_language)
        else -> stringResource(R.string.annotation_batch)
    }

    val fields: @Composable () -> Unit = {
        AnnotationChoice(
            stringResource(R.string.annotation_language), resources.annotationLanguages(), draft.options.language.ordinal,
            summary = languageHint,
        ) { draft.selectLanguage(AnnotationLanguage.entries[it]) }
        if (language == PhoneticLanguage.JAPANESE || (!draft.singleSong && language == null)) {
            AnnotationChoice(
                stringResource(R.string.annotation_japanese_style), resources.japaneseReadings(), draft.options.japanese.ordinal,
            ) { draft.selectJapaneseReading(JapaneseReading.entries[it]) }
        }
        AnnotationChoice(
            stringResource(R.string.annotation_policy), resources.annotationPolicies(), draft.options.policy.ordinal,
        ) { draft.selectPolicy(AnnotationPolicy.entries[it]) }
        if (draft.showOutputChoice) {
            AnnotationChoice(
                stringResource(R.string.annotation_output), resources.annotationOutputs(), draft.options.output.ordinal,
                summary = stringResource(R.string.annotation_output_summary),
            ) { draft.selectOutput(AnnotationOutput.entries[it]) }
        }

        if (draft.singleSong && language != null) {
            key(language) {
                ReadingOverrides(
                    language = language,
                    readings = draft.options.songOverrides,
                    songOnly = true,
                    onChange = draft::setReadings,
                ) { add ->
                    ItemMenuAction(
                        title = stringResource(R.string.annotation_song_reading),
                        onClick = add,
                    )
                }
            }
        }
    }
    when (LocalUiEngine.current) {
        UiEngine.SALT -> RoundedColumn { fields() }
        UiEngine.MIUIX -> Card(colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer)) {
            fields()
        }
    }
}

private val PhoneticLanguage.title
    get() = when (this) {
        PhoneticLanguage.JAPANESE -> R.string.annotation_japanese
        PhoneticLanguage.CANTONESE -> R.string.annotation_cantonese
    }

@Composable
private fun AnnotationChoice(
    title: String,
    labels: List<String>,
    selected: Int,
    summary: String? = null,
    onSelected: (Int) -> Unit,
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> SaltDropdownRow(title, labels, selected, sub = summary, onSelectedIndexChange = onSelected)
        UiEngine.MIUIX -> MiuixDropdownPreference(title, labels, selected, onSelected, summary = summary)
    }
}
