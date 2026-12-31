package com.lonx.lyrico.data.settings

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class TextRule(
    val value: String,
    val enabled: Boolean = true,
    val id: String = UUID.randomUUID().toString(),
)

internal fun List<TextRule>.enabledValues(): List<String> = filter { it.enabled }.map { it.value }

internal fun List<TextRule>.disabledValues(): Set<String> = filterNot { it.enabled }.mapTo(mutableSetOf()) { it.value }
