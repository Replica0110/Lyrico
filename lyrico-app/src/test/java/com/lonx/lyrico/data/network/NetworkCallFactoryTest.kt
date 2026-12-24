package com.lonx.lyrico.data.network

import com.lonx.lyrico.data.settings.NetworkProxyMode
import com.lonx.lyrico.data.settings.NetworkSettings
import com.lonx.lyrico.platform.network.DirectNetwork
import kotlinx.coroutines.flow.MutableStateFlow
import okhttp3.Cache
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy

class NetworkCallFactoryTest {
    @get:Rule val directory = TemporaryFolder()

    @Test
    fun retainedFactorySwitchesProxyAndKeepsSharedResources() {
        val settings = MutableStateFlow(NetworkSettings())
        Cache(directory.newFolder(), 1024L).use { cache ->
            val base = OkHttpClient.Builder().cache(cache).build()
            val network = DirectNetwork(base.socketFactory, base.dns::lookup)
            val calls = NetworkCallFactory(base, settings) { network }
            val initial = calls.currentClient()
            assertNull(initial.proxy)
            assertSame(initial, calls.currentClient())

            settings.value = NetworkSettings(proxyMode = NetworkProxyMode.DIRECT)
            assertEquals(Proxy.NO_PROXY, calls.currentClient().proxy)
            settings.value = NetworkSettings(proxyMode = NetworkProxyMode.CUSTOM, proxyAddress = "localhost:7890")
            assertEquals(7890, (calls.currentClient().proxy!!.address() as InetSocketAddress).port)
            settings.value = settings.value.copy(proxyAddress = "localhost:8080")
            assertEquals(8080, (calls.currentClient().proxy!!.address() as InetSocketAddress).port)

            settings.value = NetworkSettings()
            val restored = calls.currentClient()
            assertNull(restored.proxy)
            assertSame(base.proxySelector, restored.proxySelector)
            assertSame(base.dns, restored.dns)
            assertSame(base.socketFactory, restored.socketFactory)
            assertSame(base.cache, restored.cache)
            assertSame(base.connectionPool, restored.connectionPool)
            assertSame(base.dispatcher, restored.dispatcher)
        }
    }

    @Test
    fun directBindsDnsAndSocketsAndRetiresThePoolWhenTheLinkChanges() {
        val config = NetworkSettings(proxyMode = NetworkProxyMode.DIRECT)
        val settings = MutableStateFlow(config)
        val base = OkHttpClient()
        val loopback = InetAddress.getByName("127.0.0.1")
        val wifi = DirectNetwork(base.socketFactory) { listOf(loopback) }
        var selected: DirectNetwork? = wifi
        val calls = NetworkCallFactory(base, settings) { selected }
        val first = calls.currentClient()
        assertEquals(listOf(loopback), first.dns.lookup("example.invalid"))
        assertNotSame(base.connectionPool, first.connectionPool)
        assertSame(first, calls.currentClient())
        settings.value = config.copy(readTimeoutSeconds = 60)
        assertSame(first.connectionPool, calls.currentClient().connectionPool)

        val deferred = calls.newCall(Request.Builder().url("http://127.0.0.1/").build())
        wifi.invalidate()
        selected = DirectNetwork(base.socketFactory) { listOf(InetAddress.getByName("127.0.0.2")) }
        val next = calls.currentClient()
        assertNotSame(first.connectionPool, next.connectionPool)
        assertEquals("127.0.0.2", next.dns.lookup("example.invalid").single().hostAddress)
        assertThrows(DirectNetworkUnavailableException::class.java) { deferred.execute() }

        selected = null
        val noNetwork = calls.newCall(Request.Builder().url("http://127.0.0.1/").build())
        assertThrows(DirectNetworkUnavailableException::class.java) { noNetwork.execute() }
        selected = DirectNetwork(base.socketFactory, base.dns::lookup)
        assertNotSame(next.connectionPool, calls.currentClient().connectionPool)
    }

    @Test
    fun inFlightCallFinishesWithOriginalTimeoutsWhileNextCallUsesNewOnes() {
        val settings = MutableStateFlow(NetworkSettings(17, 41))
        val request = Request.Builder().url("https://example.com/").build()
        lateinit var calls: Call.Factory
        val base = OkHttpClient.Builder().addInterceptor { chain ->
            if (chain.connectTimeoutMillis() == 17_000) {
                settings.value = NetworkSettings(2, 6, NetworkProxyMode.DIRECT)
                calls.newCall(request).execute().use { assertEquals("2000/6000", it.body.string()) }
                assertFalse(chain.call().isCanceled())
            }
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                .code(200).message("OK")
                .body("${chain.connectTimeoutMillis()}/${chain.readTimeoutMillis()}".toResponseBody())
                .build()
        }.build()
        calls = NetworkCallFactory(base, settings) { DirectNetwork(base.socketFactory, base.dns::lookup) }
        calls.newCall(request).execute().use { assertEquals("17000/41000", it.body.string()) }
    }
}
