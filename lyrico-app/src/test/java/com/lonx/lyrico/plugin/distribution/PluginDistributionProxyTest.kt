package com.lonx.lyrico.plugin.distribution

import com.lonx.lyrico.data.network.NetworkCallFactory
import com.lonx.lyrico.data.settings.NetworkProxyMode
import com.lonx.lyrico.data.settings.NetworkSettings
import com.lonx.lyrico.platform.network.DirectNetwork
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.ServerSocket
import java.net.SocketAddress
import java.net.URI
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableStateFlow
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Test

class PluginDistributionProxyTest {
    @Test
    fun enabledBypassConnectsDirectlyDespiteConfiguredProxy() {
        exchange(bypass = true)
    }

    @Test
    fun disabledBypassUsesConfiguredProxy() {
        exchange(bypass = false)
    }

    @Test
    fun customProxyUsesAppConfiguredAddress() {
        exchange(bypass = false, custom = true)
    }

    private fun exchange(bypass: Boolean, custom: Boolean = false) {
        ServerSocket(0, 1, java.net.InetAddress.getByName("127.0.0.1")).use { server ->
            server.soTimeout = 5_000
            val executor = Executors.newSingleThreadExecutor()
            try {
                val incoming = executor.submit<String> {
                    server.accept().use { socket ->
                        socket.soTimeout = 5_000
                        val reader = socket.getInputStream().bufferedReader()
                        val requestLine = reader.readLine()
                        while (!reader.readLine().isNullOrEmpty()) { /* Consume headers. */ }
                        socket.getOutputStream().write(
                            "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nOK".toByteArray()
                        )
                        requestLine
                    }
                }
                var selections = 0
                val selector = object : ProxySelector() {
                    override fun select(uri: URI): List<Proxy> {
                        selections++
                        return listOf(Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", server.localPort)))
                    }

                    override fun connectFailed(uri: URI, address: SocketAddress, error: IOException) = Unit
                }
                val base = PluginDistributionClient.defaultClient().newBuilder().proxySelector(selector).build()
                val settings = MutableStateFlow(NetworkSettings(proxyMode = NetworkProxyMode.DIRECT))
                val network = DirectNetwork(base.socketFactory) { listOf(server.inetAddress) }
                val client = NetworkCallFactory(base, settings) { network }
                client.currentClient()
                settings.value = NetworkSettings(
                    proxyMode = if (custom) NetworkProxyMode.CUSTOM else if (bypass) NetworkProxyMode.DIRECT else NetworkProxyMode.SYSTEM,
                    proxyAddress = "127.0.0.1:${server.localPort}",
                )
                val url = if (bypass) "http://direct.invalid:${server.localPort}/cover" else "http://proxy-test.invalid/cover"
                client.newCall(Request.Builder().url(url).build()).execute().use {
                    assertEquals("OK", it.body.string())
                }
                assertEquals(
                    if (bypass) "GET /cover HTTP/1.1" else "GET $url HTTP/1.1",
                    incoming.get(5, TimeUnit.SECONDS),
                )
                assertEquals(if (bypass || custom) 0 else 1, selections)
                base.connectionPool.evictAll()
                base.dispatcher.executorService.shutdown()
            } finally {
                executor.shutdownNow()
            }
        }
    }
}
