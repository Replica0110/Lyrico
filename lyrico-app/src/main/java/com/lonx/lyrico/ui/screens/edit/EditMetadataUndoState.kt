package com.lonx.lyrico.ui.screens.edit

import androidx.compose.runtime.mutableStateMapOf

/** A field can restore its last reverted draft until that field changes again. */
internal class EditMetadataUndoState {
    private class Entry(val isCurrent: () -> Boolean, val restore: () -> Unit)
    private val entries = mutableStateMapOf<String, Entry>()

    fun record(key: String, isCurrent: () -> Boolean, restore: () -> Unit) {
        entries[key] = Entry(isCurrent, restore)
    }

    fun restoreAction(key: String): (() -> Unit)? {
        val entry = entries[key]?.takeIf { it.isCurrent() } ?: return null
        return {
            if (entries[key] === entry) {
                entries.remove(key)
                if (entry.isCurrent()) entry.restore()
            }
        }
    }

    fun discardChangedFields() {
        entries.keys.toList().forEach { key ->
            if (entries[key]?.isCurrent() == false) entries.remove(key)
        }
    }
}
