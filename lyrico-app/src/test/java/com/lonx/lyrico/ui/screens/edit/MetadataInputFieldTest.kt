package com.lonx.lyrico.ui.screens.edit

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.TextRange
import com.lonx.audiotag.model.AudioTagData
import com.lonx.audiotag.model.CustomTagField
import com.lonx.lyrico.R
import com.lonx.lyrico.data.editfield.EditFieldRegistry
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.effect.LocalMiuixPageBackdrop
import com.lonx.lyrico.ui.screens.batch.BatchEditCustomFieldItem
import com.lonx.lyrico.ui.screens.batch.BatchEditorGroupMiuix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MetadataInputFieldTest {
    @Test
    fun eachSimpleFieldWritesAndRestoresItsOwnValue() {
        val codes = EditFieldRegistry.fields.filter { it.simpleTextInput }.map { it.code }
        assertEquals(codes.toSet(), simpleTextFields.keys)
        val populated = codes.fold(AudioTagData()) { data, code ->
            simpleTextFields.getValue(code).write(data, code)
        }
        simpleTextFields.forEach { (code, field) ->
            assertEquals(code, field.valueOf(populated))
            assertNull(field.valueOf(field.write(populated, null)))
        }
    }

    @Test
    fun changingCardMaterialPreservesDraftSelectionAndBatchUndo() {
        var glass by mutableStateOf(true)
        var title by mutableStateOf("Original")
        var batch by mutableStateOf("<keep>")
        var rating by mutableStateOf(0)
        var selectCount = 0
        withDialogs(UiEngine.MIUIX, content = {
            val background = LocalMiuixPageBackdrop.current
            CompositionLocalProvider(LocalMiuixPageBackdrop provides if (glass) background else null) {
                Column {
                    MetadataInputField(
                        label = "Title",
                        value = title,
                        onValueChange = { title = it },
                        expanded = true,
                        onExpandedChange = {},
                        onRevert = {},
                    )
                    RatingFieldMiuix(rating) { rating = it }
                    BatchEditorGroupMiuix {
                        BatchEditCustomFieldItem(
                            keyName = "Extra",
                            expanded = true,
                            onExpandedChange = {},
                            value = batch,
                            onValueChange = { batch = it },
                            onKeep = { batch = "<keep>" },
                            onSelectFromSongs = { selectCount++ },
                        )
                    }
                }
            }
        }) {
            type("Edited", "Batch")
            fun titleInput() = nodes().first { SemanticsActions.SetSelection in it.config }
            assertTrue(titleInput().config[SemanticsActions.SetSelection].action!!.invoke(1, 4, false))
            frames(4)
            glass = false
            frames(4)
            assertEquals(TextRange(1, 4), titleInput().config[SemanticsProperties.TextSelectionRange])
            assertEquals("Edited", title)
            assertEquals("Batch", batch)
            click(activity.getString(R.string.action_undo_changes))
            frames(4)
            assertEquals("<keep>", batch)
            glass = true
            frames(4)
            click(activity.getString(R.string.action_cancel_undo))
            frames(4)
            assertEquals(listOf("Edited", "Batch"), inputs())
            click(activity.getString(R.string.batch_edit_select_from_selected_songs))
            assertEquals(1, selectCount)
            click(activity.getString(R.string.rating_stars_value, 3))
            assertEquals(3, rating)
        }
    }

    @Test
    fun restoredItemUsesCurrentDraftWithoutWritingBackItsOldText() {
        checkRestoredField(custom = false)
        checkRestoredField(custom = true)
    }

    private fun checkRestoredField(custom: Boolean) {
        var visible by mutableStateOf(true)
        var draft by mutableStateOf("Original")
        val changes = mutableListOf<String>()
        withDialogs(UiEngine.MIUIX, content = {
            val holder = rememberSaveableStateHolder()
            if (visible) holder.SaveableStateProvider("title") {
                val update: (String) -> Unit = {
                    changes.add(it)
                    draft = it
                }
                if (custom) {
                    CustomMetadataFieldEditor(
                        field = CustomTagField("EXTRA", draft),
                        expanded = true,
                        onExpandedChange = {},
                        label = "Extra",
                        isModified = false,
                        onValueChange = update,
                        onRemove = {},
                        onRevert = {},
                    )
                } else {
                    MetadataInputField(
                        label = "Title",
                        value = draft,
                        onValueChange = update,
                        expanded = true,
                        onExpandedChange = {},
                        onRevert = {},
                    )
                }
            }
        }) {
            type("Typed")
            assertEquals("Typed", draft)
            visible = false
            frames(4)
            draft = "Search result"
            visible = true
            frames(4)
            assertEquals(listOf("Search result"), inputs())
            draft = "Original"
            frames(4)
            assertEquals(listOf("Original"), inputs())
            type("Edited again")
            assertEquals(listOf("Typed", "Edited again"), changes)
        }
    }
}
