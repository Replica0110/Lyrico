package com.lonx.lyrico.platform.audio

sealed interface AudioDecodeError {
    val mimeType: String? get() = null

    data object NoAudioTrack : AudioDecodeError
    data object UnknownMimeType : AudioDecodeError
    data class ZeroSampleCount(override val mimeType: String?) : AudioDecodeError
    data class DecoderUnavailable(override val mimeType: String) : AudioDecodeError

    data class UnsupportedSampleRate(
        override val mimeType: String,
        val sampleRateHz: Int,
        val maxSampleRateHz: Int,
    ) : AudioDecodeError

    data class UnsupportedTrackFormat(
        override val mimeType: String,
        val diagnostic: String? = null,
    ) : AudioDecodeError

    data class CodecException(
        override val mimeType: String?,
        val message: String?,
        val isAlacIssue: Boolean,
    ) : AudioDecodeError

    data class GeneralException(
        override val mimeType: String?,
        val message: String?,
    ) : AudioDecodeError
}
