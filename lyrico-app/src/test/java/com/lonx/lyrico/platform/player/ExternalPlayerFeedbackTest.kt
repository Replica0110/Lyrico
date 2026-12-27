package com.lonx.lyrico.platform.player

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.SettingsRepositoryImpl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ExternalPlayerFeedbackTest {
    @Test
    fun onlyASuccessfulChooserFallbackNeedsSystemFeedback() = runBlocking {
        val app = RuntimeEnvironment.getApplication()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val repository = SettingsRepositoryImpl(app, scope)
            repository.saveDefaultPlayerComponent("missing.player/.Player")
            val launcher = ExternalPlayerLauncher(repository)
            var previews = 0
            val errors = mutableListOf<String>()
            val context = object : ContextWrapper(app) {
                var chooserAvailable = false

                override fun startActivity(intent: Intent) {
                    if (intent.action != Intent.ACTION_CHOOSER || !chooserAvailable) throw ActivityNotFoundException()
                }
            }
            val uri = Uri.parse("content://media/audio/42")
            launcher.launch(context, uri, { previews++ }) { errors.add(it) }
            assertEquals(listOf(app.getString(R.string.no_player_found)), errors)
            assertEquals(0, ShadowToast.shownToastCount())

            context.chooserAvailable = true
            launcher.launch(context, uri, { previews++ }) { errors.add(it) }
            assertEquals(1, errors.size)
            assertEquals(1, ShadowToast.shownToastCount())
            assertEquals(app.getString(R.string.player_open_failed), ShadowToast.getTextOfLatestToast())

            repository.saveDefaultPlayerComponent(ASK_FOR_PLAYER)
            launcher.launch(context, uri, { previews++ }) { errors.add(it) }
            assertEquals(0, previews)
            repository.saveDefaultPlayerComponent(null)
            launcher.launch(context, uri, { previews++ }) { errors.add(it) }
            assertEquals(1, errors.size)
            assertEquals(1, ShadowToast.shownToastCount())
            assertEquals(1, previews)
        } finally {
            scope.cancel()
        }
    }
}
