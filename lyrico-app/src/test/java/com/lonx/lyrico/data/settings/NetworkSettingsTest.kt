package com.lonx.lyrico.data.settings

import androidx.datastore.preferences.core.mutablePreferencesOf
import com.lonx.lyrico.data.network.applyNetworkSettings
import java.net.InetSocketAddress
import java.net.Proxy
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NetworkSettingsTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun absentSettingsUseDefaults() {
        assertEquals(NetworkSettings(), json.readNetworkSettings(mutablePreferencesOf()))
    }

    @Test
    fun malformedSettingsUseDefaults() {
        val prefs = mutablePreferencesOf(
            SettingsPreferenceKeys.NETWORK_SETTINGS to "invalid",
        )
        assertEquals(NetworkSettings(), json.readNetworkSettings(prefs))
    }

    @Test
    fun invalidTimeoutsAndProxyFromImportedSettingsAreNormalized() {
        val settings = NetworkSettings(-1, 999, NetworkProxyMode.CUSTOM, proxyAddress = "bad-address").normalized()
        assertEquals(1, settings.connectTimeoutSeconds)
        assertEquals(120, settings.readTimeoutSeconds)
        assertEquals(NetworkProxyMode.SYSTEM, settings.proxyMode)
    }

    @Test
    fun validatesProxyHostPortAndIpv6WithoutResolvingDns() {
        assertEquals("proxy.example", parseNetworkProxyAddress(" proxy.example:1080 ")?.hostString)
        assertEquals("::1", parseNetworkProxyAddress("[::1]:8080")?.hostString)
        for (address in listOf("", "example.com", "example.com:0", "example.com:65536", "http://example.com:80", "a:b@proxy:80", "proxy:80/path", "proxy:80?x", "proxy:80#x", "proxy:80/")) {
            assertNull(address, parseNetworkProxyAddress(address))
        }
    }

    @Test
    fun appliesSharedTimeoutsAndEachProxyModeToOkHttp() {
        for (mode in NetworkProxyMode.entries) {
            for (type in NetworkProxyType.entries) {
                val client = OkHttpClient.Builder().applyNetworkSettings(
                    NetworkSettings(17, 41, mode, type, "localhost:1080"),
                ).build()
                assertEquals(17_000, client.connectTimeoutMillis)
                assertEquals(41_000, client.readTimeoutMillis)
                when (mode) {
                    NetworkProxyMode.SYSTEM -> assertNull(client.proxy)
                    NetworkProxyMode.DIRECT -> assertEquals(Proxy.NO_PROXY, client.proxy)
                    NetworkProxyMode.CUSTOM -> {
                        assertEquals(if (type == NetworkProxyType.HTTP) Proxy.Type.HTTP else Proxy.Type.SOCKS, client.proxy?.type())
                        assertEquals("localhost", (client.proxy?.address() as InetSocketAddress).hostString)
                        assertEquals(1080, (client.proxy?.address() as InetSocketAddress).port)
                    }
                }
            }
        }
    }
}
