package com.lonx.lyrico.ui.audio

import android.media.MediaFormat
import com.lonx.lyrico.R
import com.lonx.lyrico.platform.audio.AudioDecodeError
import com.lonx.lyrico.ui.UiMessage

internal fun AudioDecodeError.toUiMessage(): UiMessage.StringResource = when (this) {
    AudioDecodeError.NoAudioTrack -> UiMessage.StringResource(R.string.audio_decode_error_no_audio_track)
    AudioDecodeError.UnknownMimeType -> UiMessage.StringResource(R.string.audio_decode_error_unknown_mime_type)
    is AudioDecodeError.ZeroSampleCount -> UiMessage.StringResource(R.string.audio_decode_error_zero_sample_count)
    is AudioDecodeError.DecoderUnavailable -> UiMessage.StringResource(
        R.string.audio_decode_error_decoder_unavailable,
        mimeType.audioFormatName(),
    )
    is AudioDecodeError.UnsupportedSampleRate -> {
        if (sampleRateHz > maxSampleRateHz) {
            UiMessage.StringResource(
                R.string.audio_decode_error_sample_rate_too_high,
                mimeType.audioFormatName(),
                sampleRateHz.toKilohertz(),
                maxSampleRateHz.toKilohertz(),
            )
        } else {
            UiMessage.StringResource(
                R.string.audio_decode_error_unsupported_sample_rate,
                mimeType.audioFormatName(),
                sampleRateHz.toKilohertz(),
            )
        }
    }
    is AudioDecodeError.UnsupportedTrackFormat -> UiMessage.StringResource(
        R.string.audio_decode_error_unsupported_track_format,
        mimeType.audioFormatName(),
    )
    is AudioDecodeError.CodecException -> {
        if (isAlacIssue) {
            UiMessage.StringResource(R.string.audio_decode_error_alac_issue)
        } else {
            UiMessage.StringResource(R.string.audio_decode_error_codec_exception, message.orEmpty())
        }
    }
    is AudioDecodeError.GeneralException -> UiMessage.StringResource(
        R.string.audio_decode_error_general,
        message.orEmpty(),
    )
}

private fun Int.toKilohertz(): String = (this / 1000.0).toString().removeSuffix(".0")

private fun String.audioFormatName(): String = when (lowercase()) {
    "audio/alac" -> "ALAC"
    "audio/ape", "audio/x-ape" -> "APE"
    MediaFormat.MIMETYPE_AUDIO_FLAC -> "FLAC"
    MediaFormat.MIMETYPE_AUDIO_MPEG -> "MP3"
    MediaFormat.MIMETYPE_AUDIO_AAC -> "AAC"
    else -> this
}
