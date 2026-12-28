package com.lonx.lyrico.ui.components.bar

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.MiuixTopBarEffect
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.withDialogs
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
class SelectionTopAppBarTest {
    @Test
    fun glassIconsAndStandardLabelsKeepSelectionActions() {
        for (bar in listOf(MiuixTopBarEffect.STANDARD, MiuixTopBarEffect.GLASS_BLUR)) {
            var all by mutableStateOf(false)
            var closed = false
            withDialogs(UiEngine.MIUIX, appearance = UiAppearanceSettings(miuixTopBar = bar), content = {
                MiuixTopBarContainer(rememberMiuixTopBarBackdrop()) {
                    SelectionTopAppBar(
                        selectedCount = if (all) 3 else 1,
                        allSelected = all,
                        scrollBehavior = rememberPageScrollBehavior(),
                        onToggleAll = { all = !all },
                        onClose = { closed = true },
                    )
                }
            }) {
                val select = activity.getString(R.string.action_select_all)
                assertEquals(bar == MiuixTopBarEffect.STANDARD, select in texts())
                click(select)
                frames()
                assertTrue(all)
                val deselect = findLabel(activity.getString(R.string.action_deselect_all))
                if (bar == MiuixTopBarEffect.GLASS_BLUR) {
                    assertTrue(generateSequence(deselect) { it.parent }.any {
                        it.config.getOrNull(SemanticsProperties.Selected) == true
                    })
                }
                click(deselect)
                assertFalse(all)
                click(activity.getString(R.string.action_close))
                assertTrue(closed)
            }
        }
    }
}
