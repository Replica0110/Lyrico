package com.lonx.lyrico.data.lyrics

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
data class AnnotationOptions(
    val enabled: Boolean = false,
    val language: AnnotationLanguage = AnnotationLanguage.AUTO,
    val policy: AnnotationPolicy = AnnotationPolicy.MISSING,
    val output: AnnotationOutput = AnnotationOutput.LINE,
    val followWords: Boolean = true,
    val japanese: JapaneseReading = JapaneseReading.ROMAJI,
    val tones: Boolean = true,
    val japaneseOverrides: Map<String, String> = emptyMap(),
    val cantoneseOverrides: Map<String, String> = emptyMap(),
    @Transient val songOverrides: Map<String, String> = emptyMap()
)

@Serializable
enum class AnnotationLanguage { AUTO, JAPANESE, CANTONESE }

@Serializable
enum class AnnotationPolicy { MISSING, FILL, REPLACE }

@Serializable
enum class AnnotationOutput { LINE, RUBY, BOTH }

@Serializable
enum class JapaneseReading { ROMAJI, HIRAGANA, KATAKANA }
