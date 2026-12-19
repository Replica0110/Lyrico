package com.lonx.audiotag.rw

import android.os.ParcelFileDescriptor
import android.util.Log
import com.lonx.audiotag.TagLib
import com.lonx.audiotag.model.AudioPictureType
import com.lonx.audiotag.model.AudioTagData
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AudioTagReader {
    private const val TAG = "AudioTagReader"

    /** TagLib resolves numeric ID3 genres to their canonical names on read. */
    fun id3GenreName(index: Int): String? = TagLib.id3GenreName(index)

    suspend fun read(
        pfd: ParcelFileDescriptor,
        readPictures: Boolean = true,
        multiValueSeparator: String = "/",
        strict: Boolean = false
    ): AudioTagData = withContext(Dispatchers.IO) {
        try {
            val metadata = TagLib.read(pfd.fd, readPictures)
                ?: throw IllegalStateException("Unable to read audio metadata")
            metadata.toAudioTagData(multiValueSeparator)
        } catch (error: Exception) {
            if (error is CancellationException || strict) throw error
            Log.e(TAG, "Unable to read audio metadata", error)
            AudioTagData()
        }
    }

    /** Match the owner first, then an unassigned picture, then the caller's fallback. */
    suspend fun readPicture(
        pfd: ParcelFileDescriptor,
        pictureType: AudioPictureType = AudioPictureType.FrontCover,
        fallbackPictureTypes: List<AudioPictureType> = emptyList(),
        fallbackToAny: Boolean = pictureType == AudioPictureType.FrontCover,
        description: String? = null
    ): ByteArray = withContext(Dispatchers.IO) {
        try {
            val types = (listOf(pictureType) + fallbackPictureTypes).map { it.tagLibName }
            TagLib.readPicture(pfd.fd, types.toTypedArray(), description?.trim(), fallbackToAny)
                ?: byteArrayOf()
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            Log.e(TAG, "Unable to read audio picture", error)
            byteArrayOf()
        } catch (error: LinkageError) {
            Log.e(TAG, "Audio tag library unavailable", error)
            byteArrayOf()
        }
    }
}
