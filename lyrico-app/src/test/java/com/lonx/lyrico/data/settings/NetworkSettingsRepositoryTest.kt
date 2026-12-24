package com.lonx.lyrico.data.settings

import android.app.Application
import androidx.datastore.preferences.core.edit
import com.lonx.lyrico.data.network.NetworkCallFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.net.Proxy

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [35], application = Application::class)
class NetworkSettingsRepositoryTest {
    @Test
    fun savesAndImportsAreVisibleToExistingCallersWhenTheyReturn() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            withTimeout(15_000) {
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
        } finally {
            scope.cancel()
        }
    }
}
