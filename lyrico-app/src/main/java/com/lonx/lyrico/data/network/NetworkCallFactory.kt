package com.lonx.lyrico.data.network

import android.system.ErrnoException
import android.system.OsConstants
import com.lonx.lyrico.data.settings.NetworkProxyMode
import com.lonx.lyrico.data.settings.NetworkSettings
import com.lonx.lyrico.platform.network.DirectNetwork
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Call
import okhttp3.ConnectionPool
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.SocketException

internal class DirectNetworkUnavailableException(cause: Throwable? = null) :
    IOException("No accessible non-VPN network", cause)

/** New calls share a client while both settings and the selected network stay the same. */
internal class NetworkCallFactory(
    private val base: OkHttpClient,
    private val settings: StateFlow<NetworkSettings?>,
    private val directNetwork: () -> DirectNetwork?,
) : Call.Factory {
    private class Snapshot(val settings: NetworkSettings, val network: DirectNetwork?, val client: OkHttpClient)

    private var cached: Snapshot? = null

    @Synchronized
    fun currentClient(): OkHttpClient {
        // Only a request racing the initial load waits. Never send it via a guessed proxy.
        val config = settings.value ?: runBlocking { settings.filterNotNull().first() }
        val direct = config.proxyMode == NetworkProxyMode.DIRECT
        val network = if (direct) directNetwork() else null
        val previous = cached
        if (previous?.settings == config && previous.network === network) return previous.client

        // Derive from the base so leaving Direct also restores its DNS, socket factory and pool.
        val builder = base.newBuilder().applyNetworkSettings(config)
        if (direct) {
            if (network != null) {
                // Never reuse a pooled connection (including HTTP/2) across networks.
                val pool = if (previous?.network === network) previous.client.connectionPool else ConnectionPool()
                builder.connectionPool(pool).socketFactory(network.socketFactory).dns(Dns(network.lookup))
            }
            builder.addInterceptor { chain ->
                // Fail through execute/onFailure, even for IP literals that skip DNS.
                if (network?.available != true) throw DirectNetworkUnavailableException()
                try {
                    chain.proceed(chain.request())
                } catch (e: SecurityException) {
                    throw DirectNetworkUnavailableException(e)
                } catch (e: SocketException) {
                    // Android's Network.bindSocket reports denied bindings as a socket error.
                    val errno = (e.cause as? ErrnoException)?.errno ?: throw e
                    if (errno != OsConstants.EPERM && errno != OsConstants.EACCES) throw e
                    throw DirectNetworkUnavailableException(e)
                }
            }
        }
        if (previous?.network != null && previous.network !== network) {
            previous.client.connectionPool.evictAll()
        }
        return builder.build().also { cached = Snapshot(config, network, it) }
    }

    override fun newCall(request: Request): Call = currentClient().newCall(request)
}
