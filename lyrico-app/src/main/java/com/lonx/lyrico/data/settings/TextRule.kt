package com.lonx.lyrico.data.settings

import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
data class TextRule(
    val value: String,
    val enabled: Boolean = true,
    val id: String = UUID.randomUUID().toString(),
)

internal fun List<TextRule>.enabledValues(): List<String> = filter { it.enabled }.map { it.value }
