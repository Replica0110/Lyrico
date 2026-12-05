package com.lonx.lyrico.data.network

import java.io.IOException
import okhttp3.MediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody
import okio.Buffer
import okio.BufferedSource
import okio.ForwardingSource
import okio.buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class NetworkStreamsTest {
    @Test
    fun readsImageBytesAndClosesResponse() {
        val body = TrackingBody()
        val client = client(body)
        assertEquals("image", client.readNetworkStream(" https://example.com/cover ") { it.readBytes().decodeToString() })
        assertTrue(body.closed)
    }

    @Test
    fun httpErrorsCloseResponseWithoutPassingErrorPageToImageDecoder() {
        val body = TrackingBody()
        val error = assertThrows(IOException::class.java) {
            client(body, code = 404).readNetworkStream("https://example.com/cover") {
                error("Decoder must not receive an HTTP error page")
            }
        }
        assertEquals("HTTP 404", error.message)
        assertTrue(body.closed)
    }

    @Test
    fun failedImageWriteStillClosesResponse() {
        val body = TrackingBody()
        assertThrows(IOException::class.java) {
            client(body).readNetworkStream("https://example.com/cover") {
                throw IOException("Destination unavailable")
            }
        }
        assertTrue(body.closed)
    }

    private fun client(body: ResponseBody, code: Int = 200): OkHttpClient =
        OkHttpClient.Builder().addInterceptor { chain ->
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("Test")
                .body(body)
                .build()
        }.build()

    private class TrackingBody : ResponseBody() {
        var closed = false
        private val stream = object : ForwardingSource(Buffer().writeUtf8("image")) {
            override fun close() {
                closed = true
                super.close()
            }
        }.buffer()

        override fun contentType(): MediaType? = null
        override fun contentLength(): Long = 5
        override fun source(): BufferedSource = stream
    }
}
