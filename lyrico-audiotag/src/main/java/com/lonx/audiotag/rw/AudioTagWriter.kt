package com.lonx.audiotag.rw

import android.os.ParcelFileDescriptor
import com.lonx.audiotag.TagLib
import com.lonx.audiotag.model.AudioPicture
import com.lonx.audiotag.model.AudioTagKeys
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AudioTagWriter {
    /**
     * Only supplied fields change. An empty value deletes its field. Null preserves the rating
     * or picture list, whereas zero and an empty list explicitly clear them.
     */
    suspend fun write(
        pfd: ParcelFileDescriptor,
        updates: Map<String, String>,
        rating: Int?,
        pictures: List<AudioPicture>?
    ): Boolean = withContext(Dispatchers.IO) {
        require(rating == null || rating in 0..5)
        require(updates.keys.none { it.uppercase() in AudioTagKeys.readKeys("RATING") }) {
            "Use the rating parameter for ratings"
        }
        if (updates.isEmpty() && rating == null && pictures == null) return@withContext true
        val fields = AudioTagKeys.expandUpdates(updates)
        TagLib.write(
            fd = pfd.fd,
            keys = fields.keys.toTypedArray(),
            values = fields.values.toTypedArray(),
            rating = rating ?: -1,
            pictures = pictures?.toTypedArray()
        )
    }
}
