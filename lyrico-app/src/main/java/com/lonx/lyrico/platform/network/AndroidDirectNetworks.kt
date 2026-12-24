package com.lonx.lyrico.platform.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkCapabilities.NET_CAPABILITY_FOREGROUND
import android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET
import android.net.NetworkCapabilities.NET_CAPABILITY_NOT_RESTRICTED
import android.net.NetworkCapabilities.NET_CAPABILITY_NOT_SUSPENDED
import android.net.NetworkCapabilities.NET_CAPABILITY_NOT_VPN
import android.net.NetworkCapabilities.NET_CAPABILITY_TRUSTED
import android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED
import android.net.NetworkCapabilities.TRANSPORT_CELLULAR
import android.net.NetworkCapabilities.TRANSPORT_ETHERNET
import android.net.NetworkCapabilities.TRANSPORT_VPN
import android.net.NetworkCapabilities.TRANSPORT_WIFI
import android.net.NetworkRequest
import android.util.Log
import java.net.InetAddress
import javax.net.SocketFactory

/** Each instance represents one network with unchanged link properties. */
internal class DirectNetwork(
    val socketFactory: SocketFactory,
    val lookup: (String) -> List<InetAddress>,
) {
    @Volatile
    var available = true
        private set

    fun invalidate() {
        available = false
    }
}

internal class AndroidDirectNetworks(context: Context) : AutoCloseable {
    private val manager = context.getSystemService(ConnectivityManager::class.java)
    private val candidates = mutableMapOf<Network, Candidate>()
    private var observing = false

    private class Candidate(val network: Network) {
        var rank: Int? = null
        var properties: LinkProperties? = null
        var blocked = false
        var route: DirectNetwork? = null

        fun invalidate() {
            route?.invalidate()
            route = null
        }
    }

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            synchronized(this@AndroidDirectNetworks) {
                val candidate = candidates.getOrPut(network) { Candidate(network) }
                candidate.rank = priority(capabilities)
                if (candidate.rank == null) candidate.invalidate()
            }
        }

        override fun onLinkPropertiesChanged(network: Network, properties: LinkProperties) {
            synchronized(this@AndroidDirectNetworks) {
                val candidate = candidates.getOrPut(network) { Candidate(network) }
                if (candidate.properties != properties) candidate.invalidate()
                candidate.properties = properties
            }
        }

        override fun onBlockedStatusChanged(network: Network, blocked: Boolean) {
            synchronized(this@AndroidDirectNetworks) {
                val candidate = candidates.getOrPut(network) { Candidate(network) }
                candidate.blocked = blocked
                if (blocked) candidate.invalidate()
            }
        }

        override fun onLost(network: Network) {
            synchronized(this@AndroidDirectNetworks) { candidates.remove(network)?.invalidate() }
        }
    }

    @Synchronized
    fun current(): DirectNetwork? {
        val connectivity = manager ?: return null
        if (!observing) {
            try {
                observe(connectivity)
            } catch (e: RuntimeException) {
                // Android can refuse registration, for example when the UID callback quota is full.
                Log.w("AndroidDirectNetworks", "Cannot observe available networks", e)
                return null
            }
        }
        val selected = candidates.values.asSequence()
            .filter { it.rank != null && it.properties != null && !it.blocked }
            .minWithOrNull(compareBy<Candidate> { it.rank }.thenBy { it.network.networkHandle })
            ?: return null
        return selected.route ?: DirectNetwork(selected.network.socketFactory) { host ->
            selected.network.getAllByName(host).toList()
        }.also { selected.route = it }
    }

    @Suppress("DEPRECATION")
    private fun observe(connectivity: ConnectivityManager) {
        val request = NetworkRequest.Builder()
            .addCapability(NET_CAPABILITY_INTERNET)
            .addCapability(NET_CAPABILITY_NOT_VPN)
            .build()
        // Observe existing networks only. Never bring up mobile data or bind the whole process.
        connectivity.registerNetworkCallback(request, callback)
        observing = true
        // Seed once so the first request does not have to wait for asynchronous callbacks.
        for (network in connectivity.allNetworks) {
            val rank = connectivity.getNetworkCapabilities(network)?.let(::priority) ?: continue
            candidates[network] = Candidate(network).also {
                it.rank = rank
                it.properties = connectivity.getLinkProperties(network)
            }
        }
    }

    @Synchronized
    override fun close() {
        if (observing) manager?.unregisterNetworkCallback(callback)
        observing = false
        candidates.values.forEach { it.invalidate() }
        candidates.clear()
    }

    private fun priority(capabilities: NetworkCapabilities): Int? = with(capabilities) {
        // The initial snapshot can also contain standby networks reserved for fast switching.
        if (!hasCapability(NET_CAPABILITY_INTERNET) || !hasCapability(NET_CAPABILITY_NOT_VPN) ||
            !hasCapability(NET_CAPABILITY_FOREGROUND) || !hasCapability(NET_CAPABILITY_NOT_SUSPENDED) ||
            !hasCapability(NET_CAPABILITY_NOT_RESTRICTED) || !hasCapability(NET_CAPABILITY_TRUSTED) ||
            hasTransport(TRANSPORT_VPN)
        ) return null
        val local = hasTransport(TRANSPORT_WIFI) || hasTransport(TRANSPORT_ETHERNET)
        when {
            local && hasCapability(NET_CAPABILITY_VALIDATED) -> 0
            hasTransport(TRANSPORT_CELLULAR) -> 1
            local -> 2
            else -> 3
        }
    }
}
