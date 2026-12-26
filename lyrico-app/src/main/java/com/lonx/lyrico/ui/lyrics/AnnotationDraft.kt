package com.lonx.lyrico.ui.lyrics

import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import com.lonx.lyrico.R
import com.lonx.lyrico.data.lyrics.AnnotationLanguage
import com.lonx.lyrico.data.lyrics.AnnotationOptions
import com.lonx.lyrico.data.lyrics.AnnotationOutput
import com.lonx.lyrico.data.lyrics.AnnotationPolicy
import com.lonx.lyrico.data.lyrics.JapaneseReading
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.PhoneticDictionaries
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.domain.lyrics.LyricsParser
import com.lonx.lyrico.domain.lyrics.document.LyricsDocumentPipeline
import com.lonx.lyrico.domain.lyrics.document.annotationLanguage
import com.lonx.lyrico.phonetics.PhoneticLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

/** Manual changes apply to this operation only. Batch language detection runs per song. */
internal class AnnotationDraft(
    defaults: AnnotationOptions,
    val installed: Set<PhoneticLanguage>,
    val singleSong: Boolean,
    private val detected: PhoneticLanguage? = null,
    @param:StringRes val error: Int? = null,
    sourceFormat: LyricsFormat? = null,
) {
    val showOutputChoice = !singleSong || sourceFormat == LyricsFormat.TTML

    var options by mutableStateOf(defaults.copy(enabled = true))
        private set

    val language: PhoneticLanguage?
        get() = when (options.language) {
            AnnotationLanguage.AUTO -> detected
            AnnotationLanguage.JAPANESE -> PhoneticLanguage.JAPANESE
            AnnotationLanguage.CANTONESE -> PhoneticLanguage.CANTONESE
        }

    val canConfirm: Boolean
        get() = error == null && (language?.let { it in installed } ?: (!singleSong && installed.isNotEmpty()))

    fun selectLanguage(selection: AnnotationLanguage) {
        val previous = language
        options = options.copy(language = selection)
        if (previous != language) setReadings(emptyMap())
    }

    fun selectPolicy(policy: AnnotationPolicy) {
        options = options.copy(policy = policy)
    }

    fun selectOutput(output: AnnotationOutput) {
        options = options.copy(output = output)
    }

    fun selectJapaneseReading(style: JapaneseReading) {
        options = options.copy(japanese = style)
    }

    fun setReadings(readings: Map<String, String>) {
        options = options.copy(songOverrides = readings)
    }
}

@Composable
internal fun rememberAnnotationDraft(
    active: Boolean,
    raw: String? = null,
    songLanguage: String? = null,
): AnnotationDraft? {
    if (!active) return null
    val dictionaries: PhoneticDictionaries = koinInject()
    val settings: SettingsRepository = koinInject()
    val draft by produceState<AnnotationDraft?>(null, raw, songLanguage) {
        value = null
        value = try {
            withContext(Dispatchers.Default) {
                val defaults = settings.annotationOptions.first()
                val document = try {
                    raw?.let { text ->
                        LyricsParser.detectFormat(text)?.let { LyricsDocumentPipeline.parse(text, it) }
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                }
                AnnotationDraft(
                    defaults = defaults,
                    installed = dictionaries.installed().mapTo(mutableSetOf()) { it.language },
                    singleSong = raw != null,
                    sourceFormat = document?.sourceFormat,
                    detected = document?.annotationLanguage(AnnotationLanguage.AUTO, songLanguage),
                    error = if (raw != null && document == null) R.string.batch_skip_unknown_format else null,
                )
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            AnnotationDraft(AnnotationOptions(), emptySet(), raw != null, error = R.string.annotation_read_failed)
        }
    }
    return draft
}

internal fun Resources.annotationLanguages() = AnnotationLanguage.entries.map {
    getString(
        when (it) {
            AnnotationLanguage.AUTO -> R.string.annotation_auto
            AnnotationLanguage.JAPANESE -> R.string.annotation_japanese
            AnnotationLanguage.CANTONESE -> R.string.annotation_cantonese
        }
    )
}

internal fun Resources.annotationPolicies() = AnnotationPolicy.entries.map {
    getString(
        when (it) {
            AnnotationPolicy.MISSING -> R.string.annotation_missing
            AnnotationPolicy.FILL -> R.string.annotation_fill
            AnnotationPolicy.REPLACE -> R.string.annotation_replace
        }
    )
}

internal fun Resources.japaneseReadings() = JapaneseReading.entries.map {
    getString(
        when (it) {
            JapaneseReading.ROMAJI -> R.string.annotation_romaji
            JapaneseReading.HIRAGANA -> R.string.annotation_hiragana
            JapaneseReading.KATAKANA -> R.string.annotation_katakana
        }
    )
}

internal fun Resources.annotationOutputs() = AnnotationOutput.entries.map {
    getString(
        when (it) {
            AnnotationOutput.LINE -> R.string.annotation_line
            AnnotationOutput.RUBY -> R.string.annotation_ruby
            AnnotationOutput.BOTH -> R.string.annotation_both
        }
    )
}
