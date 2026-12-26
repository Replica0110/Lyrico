package com.lonx.lyrico.data.settings

import android.app.Application
import androidx.datastore.preferences.core.edit
import com.lonx.lyrico.data.lyrics.AnnotationLanguage
import com.lonx.lyrico.data.lyrics.AnnotationOptions
import com.lonx.lyrico.data.lyrics.AnnotationPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [35], application = Application::class)
class AnnotationSettingsRepositoryTest {
    @Test
    fun manualDefaultsAndMatchingUseTheSameStoredOptions() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            withTimeout(15_000) {
                context.settingsDataStore.edit { it.remove(SettingsPreferenceKeys.ANNOTATION_OPTIONS) }
                val repository = SettingsRepositoryImpl(context, scope)
                assertEquals(AnnotationOptions(), repository.getLyricRenderConfig().annotation)
                coroutineScope {
                    launch(Dispatchers.IO) {
                        repository.updateAnnotationOptions { it.copy(enabled = true, language = AnnotationLanguage.CANTONESE) }
                    }
                    launch(Dispatchers.IO) {
                        repository.updateAnnotationOptions { it.copy(tones = false) }
                    }
                }
                val expected = AnnotationOptions(enabled = true, language = AnnotationLanguage.CANTONESE, tones = false)
                assertEquals(expected, repository.annotationOptions.first())
                assertEquals(expected, repository.lyricRenderConfigFlow.first().annotation)
                assertEquals(expected, repository.getLyricRenderConfig().annotation)
                for (policy in AnnotationPolicy.entries) {
                    repository.updateAnnotationOptions { it.copy(policy = policy) }
                    assertEquals(expected.copy(policy = policy), repository.lyricRenderConfigFlow.first().annotation)
                    assertEquals(expected.copy(policy = policy), repository.getLyricRenderConfig().annotation)
                }
                assertTrue(repository.importSettings("{}"))
                assertEquals(expected.copy(policy = AnnotationPolicy.REPLACE), repository.annotationOptions.first())
            }
        } finally {
            scope.cancel()
        }
    }
}
