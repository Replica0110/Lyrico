package com.lonx.lyrico.data.network

import okhttp3.Call
import okhttp3.Request
import java.io.IOException
import java.io.InputStream

/** The stream stays within the response lifetime, including when decoding or writing fails. */
internal fun <T> Call.Factory.readNetworkStream(url: String, read: (InputStream) -> T): T {
    val request = Request.Builder().url(url.trim()).build()
    return newCall(request).execute().use { response ->
        if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
        response.body.byteStream().use(read)
    }
}
