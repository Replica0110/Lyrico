package com.lonx.lyrico.phonetics.cantonese

private val spaces = Regex("\\s+")
private val toneNumber = Regex("(?<=[a-zA-Z])[1-6](?![0-9])")

internal fun String.jyutpingSyllables(): List<String> = split(spaces)

fun withoutTones(text: String): String = text.replace(toneNumber, "")
