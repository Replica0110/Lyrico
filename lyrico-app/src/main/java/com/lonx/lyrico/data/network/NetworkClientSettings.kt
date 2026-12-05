package com.lonx.lyrico.data.network

import com.lonx.lyrico.data.settings.NetworkProxyMode
import com.lonx.lyrico.data.settings.NetworkProxyType
import com.lonx.lyrico.data.settings.NetworkSettings
import com.lonx.lyrico.data.settings.parseNetworkProxyAddress
import okhttp3.OkHttpClient
import java.net.Proxy
import java.util.concurrent.TimeUnit

internal fun OkHttpClient.Builder.applyNetworkSettings(settings: NetworkSettings): OkHttpClient.Builder = apply {
    val config = settings.normalized()
    connectTimeout(config.connectTimeoutSeconds.toLong(), TimeUnit.SECONDS)
    readTimeout(config.readTimeoutSeconds.toLong(), TimeUnit.SECONDS)
    proxy(when (config.proxyMode) {
        NetworkProxyMode.SYSTEM -> null
        NetworkProxyMode.DIRECT -> Proxy.NO_PROXY
        NetworkProxyMode.CUSTOM -> Proxy(
            if (config.proxyType == NetworkProxyType.HTTP) Proxy.Type.HTTP else Proxy.Type.SOCKS,
            requireNotNull(parseNetworkProxyAddress(config.proxyAddress)),
        )
    })
}
