package com.lonx.lyrico.data.settings

import android.app.Application
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [35], application = Application::class)
class ArtistPosterSettingsTest {
    @Test
    fun firstRequestUsesThePersistedFolderAndRevisionTogether() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            withTimeout(10_000) {
                val folder = "content://picker/tree/posters"
                context.settingsDataStore.edit {
                    it[stringPreferencesKey("artist_poster_folders")] = encodeArtistPosterFolder(folder)
                    it[longPreferencesKey("artist_poster_revision")] = 8L
                }
                val settings = SettingsRepositoryImpl(context, scope)
                assertNull(settings.artistPosterSettings.value)
                val sources = settings.artistPosterSettings.filterNotNull()
                assertEquals(ArtistPosterSettings(folder, 8), sources.first())
                settings.refreshArtistPosters()
                assertEquals(ArtistPosterSettings(folder, 9), sources.first { it.revision != 8L })
                settings.clearArtistPosterFolder()
                assertNull(settings.artistPosterFolder.first())
                assertEquals(ArtistPosterSettings(null, 9), sources.first { it.folder == null })
            }
        } finally {
            scope.cancel()
        }
    }
}
