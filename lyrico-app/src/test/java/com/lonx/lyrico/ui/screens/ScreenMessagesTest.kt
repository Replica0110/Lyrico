package com.lonx.lyrico.ui.screens

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.UiMessage
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.components.message.TopMessageState
import com.lonx.lyrico.ui.screens.artist.ArtistPosterEmbedUiState
import com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterWriteFeedback
import com.lonx.lyrico.ui.screens.edit.MetadataSaveEffect
import com.lonx.lyrico.ui.screens.plugin.PluginMessage
import com.lonx.lyrico.ui.screens.plugin.PluginMessages
import com.lonx.lyrico.ui.screens.plugin.PluginUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenMessagesTest {
    @Test
    fun saveFailureEndsOnDismissalSuccessSessionChangeOrExit() {
        val messages = TopMessageState()
        var song by mutableStateOf<String?>("song")
        var request by mutableStateOf(1L)
        var success by mutableStateOf<Boolean?>(false)
        var reason by mutableStateOf("first attempt")
        withDialogs(UiEngine.MIUIX, content = {
            CompositionLocalProvider(LocalTopMessages provides messages) {
                song?.let {
                    MetadataSaveEffect(it, request, success, UiMessage.DynamicString(reason)) { success = null }
                }
            }
        }) {
            val first = messages.visible.single()
            assertNull(first.message.durationMillis)
            reason = "second attempt"
            success = false
            frames()
            assertSame(first, messages.visible.single())
            assertTrue(first.message.text.contains(reason))
            first.dismiss()
            frames()
            assertTrue(messages.visible.isEmpty())

            success = false
            frames()
            assertEquals(1, messages.visible.size)
            success = true
            frames()
            assertTrue(messages.visible.isEmpty())

            success = false
            frames()
            request++
            frames()
            assertTrue(messages.visible.isEmpty())
            success = false
            frames()
            song = "another song"
            frames()
            assertTrue(messages.visible.isEmpty())
            success = false
            frames()
            song = null
            frames()
            assertTrue(messages.visible.isEmpty())
        }
    }

    @Test
    fun pluginResultsUpdateOnlyTheirOwnProgressEvenWhenDeliveredTogether() {
        val messages = TopMessageState()
        var state by mutableStateOf(PluginUiState(messages = mapOf(1L to PluginMessage.Status.CHECKING_UPDATES)))
        withDialogs(UiEngine.MIUIX, content = {
            CompositionLocalProvider(LocalTopMessages provides messages) {
                PluginMessages(state) { id -> state = state.copy(messages = state.messages - id) }
            }
        }) {
            val check = messages.visible.single()
            assertFalse(state.isBusy)
            state = state.copy(messages = state.messages + (2L to PluginMessage.Status.NAME_SAVED))
            frames()
            assertTrue(check.message.showProgress)
            val rename = messages.visible.first()
            assertEquals(activity.getString(R.string.plugin_action_name_saved), rename.message.text)
            assertEquals(setOf(1L), state.messages.keys)

            state = state.copy(messages = state.messages + (3L to PluginMessage.Status.WORKING))
            frames()
            assertTrue(state.isBusy)
            val install = messages.visible.first()
            state = state.copy(messages = mapOf(
                1L to PluginMessage.UpdateCheck(count = 0, failures = 0),
                3L to PluginMessage.Status.INSTALLED,
            ))
            frames()
            assertFalse(state.isBusy)
            assertTrue(state.messages.isEmpty())
            assertEquals(listOf(install, rename, check), messages.visible)
            assertEquals(activity.getString(R.string.plugin_check_latest), check.message.text)
            assertEquals(activity.getString(R.string.plugin_action_imported), install.message.text)
        }
    }

    @Test
    fun posterWriteRestoresUndismissedResultInBothThemes() {
        for (engine in UiEngine.entries) {
            val messages = TopMessageState()
            var mounted by mutableStateOf(true)
            var state by mutableStateOf(ArtistPosterEmbedUiState(isRunning = true, total = 2))
            withDialogs(engine, content = {
                CompositionLocalProvider(LocalTopMessages provides messages) {
                    if (mounted) ArtistPosterWriteFeedback(
                        state = state,
                        onDismissRequest = { state = ArtistPosterEmbedUiState() },
                        onCancel = {},
                        onGrantPermission = {},
                    )
                }
            }) {
                assertTrue(activity.getString(R.string.action_abort) in texts())
                mounted = false
                frames()
                state = ArtistPosterEmbedUiState(total = 2, done = 2, message = "Written")
                mounted = true
                frames()
                assertTrue("Written" in texts())
                assertTrue(messages.visible.isEmpty())
                click(activity.getString(R.string.action_done))
                frames()
                assertFalse(state.hasContent)
                mounted = false
                frames()
                mounted = true
                frames()
                assertFalse("Written" in texts())
                assertTrue(messages.visible.isEmpty())

                state = ArtistPosterEmbedUiState(message = "Read failed")
                frames()
                assertFalse(state.hasContent)
                val error = messages.visible.single().message
                assertEquals("Read failed", error.text)
                assertEquals(MessageKind.Error, error.kind)
            }
        }
    }
}
