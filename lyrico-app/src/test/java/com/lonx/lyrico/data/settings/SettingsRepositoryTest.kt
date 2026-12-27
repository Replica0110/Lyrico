package com.lonx.lyrico.data.settings

import android.app.Application
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.lonx.lyrico.data.lyrics.AnnotationLanguage
import com.lonx.lyrico.data.lyrics.AnnotationOptions
import com.lonx.lyrico.data.lyrics.AnnotationPolicy
import com.lonx.lyrico.data.network.NetworkCallFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.net.Proxy

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [35], application = Application::class)
class SettingsRepositoryTest {
    private val context = RuntimeEnvironment.getApplication()

    @Test
    fun manualDefaultsAndMatchingUseTheSameAnnotationOptions() = runRepositoryTest { scope ->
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

    @Test
    fun firstPosterRequestUsesStoredFolderAndRevision() = runRepositoryTest(timeoutMillis = 10_000) { scope ->
        val folder = "content://picker/tree/posters"
        context.settingsDataStore.edit {
            it[stringPreferencesKey("artist_poster_folders")] = encodeArtistPosterFolder(folder)
            it[longPreferencesKey("artist_poster_revision")] = 8L
        }
        val repository = SettingsRepositoryImpl(context, scope)
        assertNull(repository.artistPosterSettings.value)
        val sources = repository.artistPosterSettings.filterNotNull()
        assertEquals(ArtistPosterSettings(folder, 8), sources.first())
        repository.refreshArtistPosters()
        assertEquals(ArtistPosterSettings(folder, 9), sources.first { it.revision != 8L })
        repository.clearArtistPosterFolder()
        assertNull(repository.artistPosterFolder.first())
        assertEquals(ArtistPosterSettings(null, 9), sources.first { it.folder == null })
    }

    @Test
    fun existingClientsSeeNetworkChangesAfterSaveAndImport() = runRepositoryTest { scope ->
        val initial = NetworkSettings(5, 7, NetworkProxyMode.DIRECT)
        context.settingsDataStore.edit {
            it[SettingsPreferenceKeys.NETWORK_SETTINGS] = Json.encodeToString(initial)
        }
        val repository = SettingsRepositoryImpl(context, scope)
        val calls = NetworkCallFactory(OkHttpClient(), repository.networkSettings) { null }
        assertEquals(Proxy.NO_PROXY, calls.currentClient().proxy)
        assertEquals(5000, calls.currentClient().connectTimeoutMillis)

        repository.updateNetworkSettings { it.copy(proxyMode = NetworkProxyMode.CUSTOM, proxyAddress = "localhost:8181") }
        assertEquals(Proxy.Type.HTTP, calls.currentClient().proxy?.type())
        assertTrue(repository.importSettings("""{"network_settings":{"proxyMode":"DIRECT","readTimeoutSeconds":13}}"""))
        assertEquals(Proxy.NO_PROXY, calls.currentClient().proxy)
        assertEquals(13000, calls.currentClient().readTimeoutMillis)
        assertTrue(repository.importSettings("{}"))
        assertEquals(13000, calls.currentClient().readTimeoutMillis)

        coroutineScope {
            repeat(6) {
                launch(Dispatchers.IO) {
                    repository.updateNetworkSettings { it.copy(readTimeoutSeconds = it.readTimeoutSeconds + 1) }
                }
            }
        }
        assertEquals(19000, calls.currentClient().readTimeoutMillis)
        assertEquals(Json.readNetworkSettings(context.settingsDataStore.data.first()), repository.networkSettings.value)
    }

    private fun runRepositoryTest(timeoutMillis: Long = 15_000, block: suspend (CoroutineScope) -> Unit) = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            withTimeout(timeoutMillis) {
                context.settingsDataStore.edit { it.clear() }
                block(scope)
            }
        } finally {
            scope.cancel()
        }
    }
}
