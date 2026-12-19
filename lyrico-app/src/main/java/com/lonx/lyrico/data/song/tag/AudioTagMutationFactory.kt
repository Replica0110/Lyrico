package com.lonx.lyrico.data.song.tag

import com.lonx.audiotag.model.AudioTagData
import com.lonx.audiotag.model.AudioTagKeys
import com.lonx.audiotag.model.CustomTagField

internal object AudioTagMutationFactory {
    /** 匹配、歌词、增益等局部请求只提供希望写入的值。 */
    fun patch(data: AudioTagData): AudioTagMutation = changes(AudioTagData(), data)

    /** 比较编辑前后的展示值，避免把未编辑的多值、曲号总数等转换成展示文本再写回。 */
    fun changes(original: AudioTagData, edited: AudioTagData): AudioTagMutation {
        val updates = buildMap {
            fun field(key: String, before: String?, after: String?) {
                if (before != after) put(key, after.orEmpty())
            }

            field("TITLE", original.title, edited.title)
            field("ARTIST", original.artist, edited.artist)
            field("ALBUM", original.album, edited.album)
            field("ALBUMARTIST", original.albumArtist, edited.albumArtist)
            field("GENRE", original.genre, edited.genre)
            field("DATE", original.date, edited.date)
            field("LANGUAGE", original.language, edited.language)
            field("TRACKNUMBER", original.trackNumber?.trim(), edited.trackNumber?.trim())
            field("DISCNUMBER", original.discNumber?.toString(), edited.discNumber?.toString())
            field("COMPOSER", original.composer, edited.composer)
            field("LYRICIST", original.lyricist, edited.lyricist)
            field("COMMENT", original.comment, edited.comment)
            field("LYRICS", original.lyrics, edited.lyrics)
            field("COPYRIGHT", original.copyright, edited.copyright)
            field("REPLAYGAIN_TRACK_GAIN", original.replayGainTrackGain, edited.replayGainTrackGain)
            field("REPLAYGAIN_TRACK_PEAK", original.replayGainTrackPeak, edited.replayGainTrackPeak)
            field("REPLAYGAIN_ALBUM_GAIN", original.replayGainAlbumGain, edited.replayGainAlbumGain)
            field("REPLAYGAIN_ALBUM_PEAK", original.replayGainAlbumPeak, edited.replayGainAlbumPeak)
            field(
                "REPLAYGAIN_REFERENCE_LOUDNESS",
                original.replayGainReferenceLoudness,
                edited.replayGainReferenceLoudness
            )

            if (original.customFields != edited.customFields) {
                val before = original.customFields.byKey()
                val after = edited.customFields.byKey()
                for (key in before.keys + after.keys) {
                    if (before[key] != after[key]) put(key, after[key].orEmpty().trim())
                }
            }
        }
        val changedPictures = edited.pictures.takeIf { it != original.pictures }
        val pictureUpdate = when {
            edited.picUrl != null -> PictureUpdate.FrontCover(
                edited.picUrl.orEmpty().trim(),
                changedPictures?.let { original.picturesExceptCover(it) }
            )
            changedPictures != null -> PictureUpdate.ReplaceAll(changedPictures)
            else -> PictureUpdate.Unchanged
        }
        return AudioTagMutation(
            updates = updates,
            rating = if (edited.rating != original.rating) edited.rating ?: 0 else null,
            pictureUpdate = pictureUpdate
        )
    }

    private fun List<CustomTagField>.byKey(): Map<String, String> = buildMap {
        for (field in this@byKey) {
            val key = field.key.trim().uppercase()
            if (key.isNotEmpty() && !AudioTagKeys.isReserved(key)) put(key, field.value)
        }
    }
}
