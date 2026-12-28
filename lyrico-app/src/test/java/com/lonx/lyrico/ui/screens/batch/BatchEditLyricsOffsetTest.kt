package com.lonx.lyrico.ui.screens.batch

import android.app.Application
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lonx.lyrico.data.editfield.EditFieldRegistry
import com.lonx.lyrico.data.editfield.toEditFieldBlocks
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.withDialogs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28, 35], application = Application::class, qualifiers = "zh-rCN-w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BatchEditLyricsOffsetTest {
    @Test
    fun holdingStepsUntilReleaseOrLimitAndStopsWhenSaving() {
        val blocks = listOf(EditFieldRegistry.fieldMap.getValue("lyrics_offset")).toEditFieldBlocks()
        for (engine in listOf(UiEngine.MIUIX, UiEngine.SALT)) {
            var state by mutableStateOf(BatchEditUiState())
            val changes = mutableListOf<Long>()
            withDialogs(engine, content = {
                LazyColumn {
                    BatchEditFieldBlocks(
                        fieldBlocks = blocks,
                        collapsedFields = emptySet(),
                        onFieldExpandedChange = { _, _ -> },
                        uiState = state,
                        onCustomValueChange = { _, _ -> },
                        onKeepCustomField = {},
                        onSelectCustomValues = {},
                        onCoverClick = {},
                        onRatingChange = {},
                        onResetRating = {},
                        onOffsetChange = {
                            changes += it
                            state = state.withLyricsOffset(it)
                        },
                        onFieldValueChange = { _, _ -> },
                        onSelectFieldValues = {},
                    )
                }
            }) {
                val beforeRelease = hold("+100ms") {
                    frames(65)
                    changes.toList()
                }
                frames()
                assertTrue("$engine $changes", beforeRelease.size > 1)
                assertEquals(beforeRelease.indices.map { (it + 1) * 100L }, beforeRelease)
                assertEquals(beforeRelease, changes)

                val minus = if (engine == UiEngine.SALT) "−100ms" else "-100ms"
                for ((label, sign) in listOf("+100ms" to 1L, minus to -1L)) {
                    changes.clear()
                    state = state.copy(lyricsOffset = sign * 9_850L)
                    frames()
                    hold(label) { frames(65) }
                    frames()
                    assertEquals(listOf(sign * 9_950L, sign * 10_000L), changes)
                }

                changes.clear()
                state = BatchEditUiState()
                frames()
                val submittedOffset = hold("+100ms") {
                    frames(65)
                    assertTrue(changes.size > 1)
                    val offset = state.lyricsOffset
                    state = state.copy(isSaving = true)
                    // 等待禁用状态应用到按钮，再检查仍按住时和再次按下时是否还有回调。
                    frames(2)
                    changes.clear()
                    frames(30)
                    offset
                }
                hold(minus) { frames(65) }
                frames()
                assertEquals(submittedOffset, state.lyricsOffset)
                assertTrue("$engine $changes", changes.isEmpty())
            }
        }
    }
}
