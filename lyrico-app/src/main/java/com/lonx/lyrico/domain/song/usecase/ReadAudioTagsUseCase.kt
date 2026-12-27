package com.lonx.lyrico.domain.song.usecase

import com.lonx.audiotag.model.AudioTagData
import com.lonx.lyrico.data.song.tag.AudioTagReadOptions
import com.lonx.lyrico.data.song.tag.AudioTagRepository

class ReadAudioTagsUseCase(
    private val audioTagRepository: AudioTagRepository
) {
    suspend operator fun invoke(uri: String, fileName: String? = null): AudioTagData =
        audioTagRepository.read(uri, AudioTagReadOptions(strict = true, fileName = fileName?.takeIf { it.isNotBlank() }))
}
