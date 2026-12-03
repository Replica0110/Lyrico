package com.lonx.lyrico.ui.screens.edit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class EditMetadataUndoStateTest {
    @Test
    fun restoreRemainsAvailableAfterOtherFieldsChangeAndRunsOnce() {
        val state = EditMetadataUndoState()
        var title = "original"
        var artist = "original artist"
        state.record("title", { title == "original" }) { title = "draft" }
        artist = "new artist"
        state.discardChangedFields()

        val restore = requireNotNull(state.restoreAction("title"))
        restore()
        title = "later draft"
        restore()

        assertEquals("later draft", title)
        assertEquals("new artist", artist)
        assertNull(state.restoreAction("title"))
    }

    @Test
    fun editingTheRevertedFieldDiscardsItsOldDraft() {
        val state = EditMetadataUndoState()
        var value = "original"
        state.record("lyrics", { value == "original" }) { value = "draft" }
        value = "new draft"
        state.discardChangedFields()
        value = "original"

        assertNull(state.restoreAction("lyrics"))
    }

    @Test
    fun aStaleButtonCannotRestoreOverANewerRecord() {
        val state = EditMetadataUndoState()
        var value = "original"
        state.record("title", { value == "original" }) { value = "first draft" }
        val oldButton = requireNotNull(state.restoreAction("title"))
        state.record("title", { value == "original" }) { value = "second draft" }

        oldButton()

        assertEquals("original", value)
        assertNotNull(state.restoreAction("title"))
        state.restoreAction("title")?.invoke()
        assertEquals("second draft", value)
    }

    @Test
    fun aButtonChecksOwnershipAgainWhenClicked() {
        val state = EditMetadataUndoState()
        var currentSong = "first song"
        var restored = false
        state.record("picture", { currentSong == "first song" }) { restored = true }
        val oldButton = requireNotNull(state.restoreAction("picture"))
        currentSong = "second song"

        oldButton()

        assertEquals(false, restored)
        assertNull(state.restoreAction("picture"))
    }
}
