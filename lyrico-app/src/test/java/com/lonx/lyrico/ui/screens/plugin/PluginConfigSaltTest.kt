package com.lonx.lyrico.ui.screens.plugin

import android.app.Application
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.material3.ripple
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.ThemeMode
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.lonx.lyrico.ui.theme.LyricoSaltTheme
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PluginConfigSaltTest {
    @Test
    fun sourceStartsBelowMissingUpdateAddress() = checkAddresses(null)

    @Test
    fun sourceStartsBelowWrappedUpdateAddress() =
        checkAddresses("https://example.org/plugins/releases/latest/download/update.json")

    private fun checkAddresses(update: String?) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        val root = ComposeView(activity)
        val source = "https://example.org/plugins/releases/latest/download/catalog.json"
        try {
            root.setContent {
                CompositionLocalProvider(LocalUiEngine provides UiEngine.SALT) {
                    LyricoSaltTheme(ThemeMode.LIGHT, Color.Blue, false, ripple()) {
                        PluginConfigSalt(
                            title = "AMLL",
                            uiState = SearchSourceConfigUiState(updateUrl = update, installSourceUrl = source),
                            hasConfigContent = false,
                            onSave = {},
                            onBack = {},
                            onValueChange = { _, _ -> },
                        )
                    }
                }
            }
            activity.setContentView(root)
            root.measure(
                View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(1600, View.MeasureSpec.EXACTLY),
            )
            root.layout(0, 0, 720, 1600)
            val owner = (root.getChildAt(0) as ViewRootForTest).semanticsOwner
            val nodes = owner.getAllSemanticsNodes(mergingEnabled = false)
            fun bounds(text: String) = nodes.single { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == text } == true
            }.boundsInRoot

            val value = bounds(update ?: "—")
            val label = bounds(activity.getString(R.string.plugin_install_source))
            assertTrue(value.height > 0 && label.height > 0)
            assertTrue("update=$value, source=$label", value.bottom <= label.top)
            assertTrue(label.bottom <= bounds(source).top)
        } finally {
            controller.pause().stop().destroy()
        }
    }
}
