package com.lonx.lyrico.ui.screens.batch

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.dialog.withDialogs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BatchRenameMiuixTest {
    @Test
    fun choosingPresetReplacesTypedFormatOnceAndClosesMenu() {
        val state = BatchRenameUiState(presetFormats = listOf("@1", "@1 - @2"))
        var format by mutableStateOf("@1")
        var expanded by mutableStateOf(false)
        val changes = mutableListOf<String>()
        withDialogs(UiEngine.MIUIX, content = {
            BatchRenameConfigTab(
                bottomPadding = 0.dp,
                scrollBehavior = rememberPageScrollBehavior(),
                renameFormat = format,
                uiState = state,
                showDropdowns = expanded,
                onDropdownVisibleChange = { expanded = it },
                showPlaceholderInfo = false,
                onShowPlaceholderInfoChange = {},
                onFormatChange = {
                    changes.add(it)
                    format = it
                },
                onExecuteRename = {},
                errorMessage = null,
            )
        }) {
            type("Draft")
            val label = activity.getString(R.string.rename_format)
            click(nodes().single { label in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() })
            frames()
            click("@1 - @2")
            frames()
            assertFalse(expanded)
            assertEquals(listOf("Draft", "@1 - @2"), changes)
            assertEquals(listOf("@1 - @2"), inputs())
        }
    }
}
