package com.lonx.lyrico.data.song.tag

import com.lonx.audiotag.model.AudioTagData

interface AudioTagRepository {
    suspend fun read(
        uri: String,
        options: AudioTagReadOptions = AudioTagReadOptions()
    ): AudioTagData

    suspend fun write(
        uri: String,
        mutation: AudioTagMutation,
        readBackPictures: Boolean = false
    ): AudioTagWriteResult
}
