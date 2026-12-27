package com.lonx.lyrico.platform.audio

import android.content.Context
import androidx.core.net.toUri
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Interleaved float PCM for ReplayGain, or signed 16-bit PCM for preview. */
internal class FfmpegAudioDecoder(
    context: Context,
    uriString: String,
    pcm16: Boolean = false,
) : PcmDecoder {
    companion object {
        init { System.loadLibrary("ffmpeg-decoder") }
    }

    private var pointer: Long = context.contentResolver.openAssetFileDescriptor(uriString.toUri(), "r")?.use {
        openNative(it.parcelFileDescriptor.fd, it.startOffset, it.length, pcm16)
    } ?: throw IOException("Cannot open audio file")

    override val sampleRate: Int
    override val channels: Int
    override val durationUs: Long
    /** Sample frames per channel, or zero if the stream has no known duration. */
    override val frameCount: Long
    val mimeType: String

    init {
        try {
            check(pointer != 0L) { "Cannot initialize audio decoder" }
            mimeType = mimeTypeNative(pointer)
            val format = formatNative(pointer)
            sampleRate = format[0]
            channels = format[1]
            durationUs = durationNative(pointer)
            frameCount = frameCountNative(pointer)
        } catch (error: Throwable) {
            close()
            throw error
        }
    }

    /** The decoder owns this buffer until the next read, seek or close. */
    override fun read(): ByteBuffer? {
        check(pointer != 0L) { "Decoder is closed" }
        return readNative(pointer)?.order(ByteOrder.nativeOrder())
    }

    override fun seekToFrame(frame: Long) {
        check(pointer != 0L) { "Decoder is closed" }
        require(frame >= 0L)
        seekToFrameNative(pointer, frame)
    }

    override fun close() {
        if (pointer != 0L) {
            closeNative(pointer)
            pointer = 0
        }
    }

    private external fun openNative(fd: Int, offset: Long, length: Long, pcm16: Boolean): Long
    private external fun formatNative(pointer: Long): IntArray
    private external fun mimeTypeNative(pointer: Long): String
    private external fun durationNative(pointer: Long): Long
    private external fun frameCountNative(pointer: Long): Long
    private external fun seekToFrameNative(pointer: Long, frame: Long)
    private external fun readNative(pointer: Long): ByteBuffer?
    private external fun closeNative(pointer: Long)
}
