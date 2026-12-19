package com.lonx.lyrico.data.song.tag

import androidx.core.net.toUri
import com.lonx.lyrico.data.artwork.validArtwork
import com.lonx.lyrico.data.song.file.AudioFileAccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

interface ImageBytesFetcher {
    suspend fun fetch(source: String): ByteArray?
}

class DefaultImageBytesFetcher(
    private val fileAccess: AudioFileAccess,
    private val okHttpClient: OkHttpClient
) : ImageBytesFetcher {
    override suspend fun fetch(source: String): ByteArray? = withContext(Dispatchers.IO) {
        val bytes = if (source.startsWith("http://", ignoreCase = true) || source.startsWith("https://", ignoreCase = true)) {
            fetchUrl(source)
        } else {
            fileAccess.openInputBytes(source.toUri())
        }
        bytes?.validArtwork()
    }

    private fun fetchUrl(url: String): ByteArray? {
        val request = Request.Builder().url(url).build()
        return okHttpClient.newCall(request).execute().use { response ->
            if (response.isSuccessful) response.body.bytes() else null
        }
    }
}
