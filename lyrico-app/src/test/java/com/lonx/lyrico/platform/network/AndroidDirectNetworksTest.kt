package com.lonx.lyrico.platform.network

import android.app.Application
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.NetworkCapabilities
import android.net.NetworkCapabilities.NET_CAPABILITY_FOREGROUND
import android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET
import android.net.NetworkCapabilities.NET_CAPABILITY_NOT_SUSPENDED
import android.net.NetworkCapabilities.NET_CAPABILITY_NOT_VPN
import android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED
import android.net.NetworkCapabilities.TRANSPORT_CELLULAR
import android.net.NetworkCapabilities.TRANSPORT_ETHERNET
import android.net.NetworkCapabilities.TRANSPORT_VPN
import android.net.NetworkCapabilities.TRANSPORT_WIFI
import android.net.NetworkInfo
import android.system.ErrnoException
import android.system.OsConstants
import com.lonx.lyrico.data.network.DirectNetworkUnavailableException
import com.lonx.lyrico.data.network.NetworkCallFactory
import com.lonx.lyrico.data.settings.NetworkProxyMode
import com.lonx.lyrico.data.settings.NetworkSettings
import kotlinx.coroutines.flow.MutableStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetwork
import org.robolectric.shadows.ShadowNetworkCapabilities
import org.robolectric.shadows.ShadowNetworkInfo
import java.net.SocketException

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [35], application = Application::class)
class AndroidDirectNetworksTest {
    private val app = RuntimeEnvironment.getApplication()
    private val manager = shadowOf(app.getSystemService(ConnectivityManager::class.java)!!)

    @Test
    @Suppress("DEPRECATION")
    fun initialRequestFiltersVpnAndStandbyCellularBeforeCallbacks() {
        manager.clearAllNetworks()
        val wifi = ShadowNetwork.newInstance(101)
        val vpn = ShadowNetwork.newInstance(102)
        val standby = ShadowNetwork.newInstance(105)
        val candidates = mapOf(
            wifi to capabilities(TRANSPORT_WIFI, validated = false),
            vpn to capabilities(TRANSPORT_VPN),
            standby to capabilities(TRANSPORT_CELLULAR).also { shadowOf(it).removeCapability(NET_CAPABILITY_FOREGROUND) },
        )
        for ((network, caps) in candidates) {
            val type = if (network == standby) ConnectivityManager.TYPE_MOBILE else ConnectivityManager.TYPE_WIFI
            manager.addNetwork(network, ShadowNetworkInfo.newInstance(
                NetworkInfo.DetailedState.CONNECTED, type, 0, true, true
            ))
            manager.setNetworkCapabilities(network, caps)
            manager.setLinkProperties(network, LinkProperties())
        }

        AndroidDirectNetworks(app).use { networks ->
            val route = requireNotNull(networks.current())
            val settings = MutableStateFlow(NetworkSettings(proxyMode = NetworkProxyMode.DIRECT))
            val base = OkHttpClient()
            val calls = NetworkCallFactory(base, settings, networks::current)
            assertSame(wifi.socketFactory, calls.currentClient().socketFactory)
            settings.value = NetworkSettings()
            assertSame(base.socketFactory, calls.currentClient().socketFactory)
            val callback = manager.networkCallbacks.single()
            callback.onCapabilitiesChanged(wifi, capabilities(TRANSPORT_WIFI))
            callback.onLinkPropertiesChanged(wifi, LinkProperties())
            assertSame(route, networks.current())
            callback.onLost(wifi)
            assertFalse(route.available)
            assertNull(networks.current())
        }
        assertTrue(manager.networkCallbacks.isEmpty())
    }

    @Test
    fun onlyDeniedBindingsAreReportedAsUnavailable() {
        val settings = MutableStateFlow(NetworkSettings(proxyMode = NetworkProxyMode.DIRECT))
        val request = Request.Builder().url("https://direct.invalid/").build()
        val base = OkHttpClient()
        for (errno in listOf(OsConstants.EPERM, OsConstants.EACCES, OsConstants.ECONNRESET)) {
            val failure = SocketException().apply { initCause(ErrnoException("bindSocket", errno)) }
            val calls = NetworkCallFactory(base, settings) { DirectNetwork(base.socketFactory) { throw failure } }
            if (errno == OsConstants.ECONNRESET) {
                val error = assertThrows(SocketException::class.java) { calls.newCall(request).execute() }
                assertSame(failure, error)
            } else {
                val error = assertThrows(DirectNetworkUnavailableException::class.java) { calls.newCall(request).execute() }
                assertSame(failure, error.cause)
            }
        }
    }

    @Test
    fun callbacksTrackValidationBlockingAndLinkChanges() {
        manager.clearAllNetworks()
        AndroidDirectNetworks(app).use { networks ->
            assertNull(networks.current())
            val callback = manager.networkCallbacks.single()
            val wifi = ShadowNetwork.newInstance(103)
            val cell = ShadowNetwork.newInstance(104)
            callback.onLinkPropertiesChanged(wifi, LinkProperties())
            callback.onCapabilitiesChanged(wifi, capabilities(TRANSPORT_WIFI).also {
                shadowOf(it).removeCapability(NET_CAPABILITY_NOT_VPN)
            })
            assertNull(networks.current())
            callback.onCapabilitiesChanged(wifi, capabilities(TRANSPORT_ETHERNET).also {
                shadowOf(it).removeCapability(NET_CAPABILITY_INTERNET)
            })
            assertNull(networks.current())
            callback.onCapabilitiesChanged(wifi, capabilities(TRANSPORT_WIFI, validated = false))
            callback.onCapabilitiesChanged(cell, capabilities(TRANSPORT_CELLULAR))
            callback.onLinkPropertiesChanged(cell, LinkProperties())
            assertSame(cell.socketFactory, networks.current()?.socketFactory)
            callback.onCapabilitiesChanged(cell, capabilities(TRANSPORT_CELLULAR).also {
                shadowOf(it).removeCapability(NET_CAPABILITY_NOT_SUSPENDED)
            })
            assertSame(wifi.socketFactory, networks.current()?.socketFactory)
            callback.onCapabilitiesChanged(cell, capabilities(TRANSPORT_CELLULAR))
            callback.onCapabilitiesChanged(wifi, capabilities(TRANSPORT_WIFI))
            val first = requireNotNull(networks.current())
            assertSame(wifi.socketFactory, first.socketFactory)
            callback.onLinkPropertiesChanged(wifi, LinkProperties().apply { interfaceName = "wlan0" })
            assertFalse(first.available)
            val second = requireNotNull(networks.current())
            assertNotSame(first, second)
            callback.onBlockedStatusChanged(wifi, true)
            assertFalse(second.available)
            assertSame(cell.socketFactory, networks.current()?.socketFactory)
            callback.onBlockedStatusChanged(wifi, false)
            assertSame(wifi.socketFactory, networks.current()?.socketFactory)
            callback.onLost(cell)
            callback.onCapabilitiesChanged(wifi, capabilities(TRANSPORT_VPN))
            assertNull(networks.current())
        }
    }

    private fun capabilities(transport: Int, validated: Boolean = true): NetworkCapabilities =
        ShadowNetworkCapabilities.newInstance().also {
            shadowOf(it).addTransportType(transport)
            shadowOf(it).addCapability(NET_CAPABILITY_FOREGROUND)
            shadowOf(it).addCapability(NET_CAPABILITY_NOT_SUSPENDED)
            shadowOf(it).addCapability(NET_CAPABILITY_INTERNET)
            shadowOf(it).addCapability(NET_CAPABILITY_NOT_VPN)
            if (validated) shadowOf(it).addCapability(NET_CAPABILITY_VALIDATED)
        }
}
