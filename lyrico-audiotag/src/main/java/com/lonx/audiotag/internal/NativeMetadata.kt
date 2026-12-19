package com.lonx.audiotag.internal

import androidx.annotation.Keep
import com.lonx.audiotag.model.AudioPicture
import com.lonx.audiotag.model.AudioPictureSupport
import com.lonx.audiotag.model.AudioTagData
import com.lonx.audiotag.model.AudioTagKeys
import com.lonx.audiotag.model.CustomTagField

/** Constructed by jni_metadata.cpp in one pass over the file. */
@Keep
internal class NativeMetadata(
    private val length: Int,
    private val bitrate: Int,
    private val sampleRate: Int,
    private val channels: Int,
    private val rating: Int,
    private val pictureSupport: Int,
    private val properties: HashMap<String, Array<String>>,
    private val pictures: Array<AudioPicture>
) {
    companion object {
        // JNI ranks owners before picture types. Use the same Unicode whitespace and
        // case rules as the artist editor, without copying the image bytes to Kotlin.
        @JvmStatic
        fun ownerRank(description: String, requested: String): Int = when {
            description.isBlank() -> 1
            description.trim().equals(requested, ignoreCase = true) -> 0
            else -> 2
        }
    }

    fun toAudioTagData(separator: String): AudioTagData {
        fun text(key: String): String? {
            for (candidate in AudioTagKeys.readKeys(key)) {
                val values = properties[candidate] ?: continue
                if (values.size == 1) {
                    values[0].trim().takeIf { it.isNotEmpty() }?.let { return it }
                } else {
                    val parts = values.map { it.trim() }.filter { it.isNotEmpty() }
                    if (parts.isNotEmpty()) return parts.joinToString(separator)
                }
            }
            return null
        }

        fun number(key: String): Int? =
            AudioTagKeys.readKeys(key).firstNotNullOfOrNull { candidate ->
                properties[candidate]?.firstOrNull()?.substringBefore('/')?.trim()?.toIntOrNull()
            }

        val customFields = properties.mapNotNull { (key, values) ->
            if (AudioTagKeys.isReserved(key)) null else CustomTagField(key, values.joinToString("; "))
        }.sortedBy { it.key.uppercase() }

        return AudioTagData(
            title = text("TITLE"),
            artist = text("ARTIST"),
            album = text("ALBUM"),
            albumArtist = text("ALBUMARTIST"),
            genre = text("GENRE"),
            date = text("DATE"),
            language = text("LANGUAGE"),
            trackNumber = number("TRACKNUMBER")?.toString(),
            discNumber = number("DISCNUMBER"),
            composer = text("COMPOSER"),
            lyricist = text("LYRICIST"),
            comment = text("COMMENT"),
            lyrics = text("LYRICS"),
            copyright = text("COPYRIGHT"),
            rating = if (rating >= 0) rating.takeIf { it in 1..5 } else legacyRating(),
            replayGainTrackGain = text("REPLAYGAIN_TRACK_GAIN"),
            replayGainTrackPeak = text("REPLAYGAIN_TRACK_PEAK"),
            replayGainAlbumGain = text("REPLAYGAIN_ALBUM_GAIN"),
            replayGainAlbumPeak = text("REPLAYGAIN_ALBUM_PEAK"),
            replayGainReferenceLoudness = text("REPLAYGAIN_REFERENCE_LOUDNESS"),
            durationMilliseconds = length,
            bitrate = bitrate,
            sampleRate = sampleRate,
            channels = channels,
            rawProperties = properties,
            customFields = customFields,
            pictures = pictures.asList(),
            pictureSupport = when (pictureSupport) {
                1 -> AudioPictureSupport.FrontAndBack
                2 -> AudioPictureSupport.Typed
                else -> AudioPictureSupport.CoverOnly
            }
        )
    }

    private fun legacyRating(): Int? {
        val raw = AudioTagKeys.readKeys("RATING").firstNotNullOfOrNull { key ->
            properties[key]?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }
        } ?: return null
        if ('|' in raw) {
            val value = raw.substringAfter('|').substringBefore('|').toIntOrNull() ?: return null
            return when {
                value >= 255 -> 5
                value >= 196 -> 4
                value >= 128 -> 3
                value >= 64 -> 2
                value > 0 -> 1
                else -> null
            }
        }
        val value = raw.toIntOrNull() ?: return null
        return when {
            value <= 0 -> null
            value <= 5 -> value
            else -> (value / 20).coerceIn(1, 5)
        }
    }
}
