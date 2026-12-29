package com.lonx.lyrico.ui.components.lyrics

import android.app.Application
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import com.lonx.lyrico.R
import com.lonx.lyrico.data.lyrics.AnnotationLanguage
import com.lonx.lyrico.data.lyrics.AnnotationOptions
import com.lonx.lyrico.data.lyrics.LyricsOperation
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.lyrics.AnnotationDraft
import com.lonx.lyrico.ui.screens.batch.BatchLyricsFormatConfigBottomSheet
import com.lonx.lyrico.ui.screens.batch.BatchLyricsFormatUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AnnotationSheetTest {
    @Test
    fun glassMiuixSingleSong() = checkDraftUpdates(UiEngine.MIUIX, batch = false)

    @Test
    fun glassMiuixBatch() = checkDraftUpdates(UiEngine.MIUIX, batch = true)

    @Test
    fun standardMiuixSingleSong() = checkDraftUpdates(UiEngine.MIUIX, batch = false, glass = false)

    @Test
    fun standardMiuixBatch() = checkDraftUpdates(UiEngine.MIUIX, batch = true, glass = false)

    @Test
    fun saltSingleSong() = checkDraftUpdates(UiEngine.SALT, batch = false)

    @Test
    fun saltBatch() = checkDraftUpdates(UiEngine.SALT, batch = true)

    private fun checkDraftUpdates(engine: UiEngine, batch: Boolean, glass: Boolean = true) {
        var show by mutableStateOf(false)
        var draft = mutableStateOf<AnnotationDraft?>(null)
        var submitted: AnnotationOptions? = null
        var pageCompositions = 0
        withDialogs(engine, UiAppearanceSettings(miuixGlass = glass), content = {
            SideEffect { pageCompositions++ }
            if (batch) {
                BatchLyricsFormatConfigBottomSheet(
                    state = BatchLyricsFormatUiState(operation = LyricsOperation.ANNOTATE, showConfigDialog = show),
                    annotation = draft,
                    onDismiss = { show = false }, onFormat = {}, onConcurrency = {},
                    onTwoColumnMapping = {}, onThreeColumnMapping = {}, onConfirm = { submitted = it },
                )
            } else {
                LyricsProcessingSheet(
                    show = show, raw = "[00:01.00]Test", operation = LyricsOperation.ANNOTATE,
                    annotation = draft,
                    onDismiss = { show = false }, onConfirm = { submitted = it.annotation },
                )
            }
        }) {
            val loading = activity.getString(R.string.annotation_working)
            val confirm = activity.getString(if (batch) R.string.lyrics_process_action else R.string.confirm)
            fun canConfirm() = generateSequence(findLabel(confirm)) { it.parent }
                .none { SemanticsProperties.Disabled in it.config }

            fun checkAndConfirm(expected: AnnotationLanguage) {
                assertFalse(loading in texts())
                assertTrue(activity.getString(R.string.annotation_language) in texts())
                assertTrue(canConfirm())
                click(confirm)
                assertEquals(expected, submitted?.language)
            }

            // 模拟打开弹层后，注音准备在下一帧之前完成。
            show = true
            frames(1)
            val options = AnnotationOptions(language = AnnotationLanguage.CANTONESE)
            draft.value = AnnotationDraft(options, singleSong = !batch)
            frames()
            checkAndConfirm(AnnotationLanguage.CANTONESE)

            show = false
            frames()
            draft = mutableStateOf(null)
            show = true
            frames()
            assertTrue(loading in texts())
            assertFalse(canConfirm())

            // 弹层应独立观察结果，即使页面不重组也能显示并提交新选项。
            val before = pageCompositions
            draft.value = AnnotationDraft(options.copy(language = AnnotationLanguage.JAPANESE), singleSong = !batch)
            frames()
            assertEquals(before, pageCompositions)
            checkAndConfirm(AnnotationLanguage.JAPANESE)
        }
    }
}
