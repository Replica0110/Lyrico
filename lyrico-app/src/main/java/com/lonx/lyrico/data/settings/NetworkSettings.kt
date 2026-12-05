package com.lonx.lyrico.data.settings

import androidx.datastore.preferences.core.Preferences
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.InetSocketAddress

@Serializable
enum class NetworkProxyMode { SYSTEM, DIRECT, CUSTOM }

@Serializable
enum class NetworkProxyType { HTTP, SOCKS }

@Serializable
data class NetworkSettings(
    val connectTimeoutSeconds: Int = 10,
    val readTimeoutSeconds: Int = 30,
    val proxyMode: NetworkProxyMode = NetworkProxyMode.SYSTEM,
    val proxyType: NetworkProxyType = NetworkProxyType.HTTP,
    val proxyAddress: String = "",
) {
    fun normalized(): NetworkSettings = copy(
        connectTimeoutSeconds = connectTimeoutSeconds.coerceIn(1, 120),
        readTimeoutSeconds = readTimeoutSeconds.coerceIn(1, 120),
        proxyAddress = proxyAddress.trim(),
        proxyMode = if (proxyMode == NetworkProxyMode.CUSTOM && parseNetworkProxyAddress(proxyAddress) == null) {
            NetworkProxyMode.SYSTEM
        } else proxyMode,
    )
}

internal fun parseNetworkProxyAddress(raw: String): InetSocketAddress? {
    val value = raw.trim()
    if (value.contains("://")) return null
    val port = value.substringAfterLast(':', "").toIntOrNull()?.takeIf { it in 1..65535 } ?: return null
    val url = "http://$value".toHttpUrlOrNull() ?: return null
    if (url.username.isNotEmpty() || url.password.isNotEmpty() || url.encodedPath != "/" ||
        url.query != null || url.fragment != null || value.endsWith('/')
    ) return null
    return InetSocketAddress.createUnresolved(url.host, port)
}

internal fun Json.readNetworkSettings(preferences: Preferences): NetworkSettings =
    preferences[SettingsPreferenceKeys.NETWORK_SETTINGS]?.let { raw ->
        runCatching { decodeFromString<NetworkSettings>(raw).normalized() }.getOrNull()
    } ?: NetworkSettings()
