package com.lonx.audiotag

import androidx.annotation.Keep
import com.lonx.audiotag.internal.NativeMetadata
import com.lonx.audiotag.model.AudioPicture

/** Native calls borrow the descriptor for the duration of the call. */
@Keep
internal object TagLib {
    init {
        System.loadLibrary("taglib")
    }

    @JvmStatic
    external fun read(fd: Int, readPictures: Boolean): NativeMetadata?

    @JvmStatic
    external fun id3GenreName(index: Int): String?

    @JvmStatic
    external fun readPicture(
        fd: Int,
        types: Array<String>,
        description: String?,
        fallbackToAny: Boolean
    ): ByteArray?

    @JvmStatic
    external fun write(
        fd: Int,
        keys: Array<String>,
        values: Array<String>,
        rating: Int,
        pictures: Array<AudioPicture>?
    ): Boolean
}
