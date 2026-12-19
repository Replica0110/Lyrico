package com.lonx.lyrico.data.song.tag

import com.lonx.audiotag.model.AudioPicture
import com.lonx.audiotag.model.AudioPictureSupport
import com.lonx.audiotag.model.AudioPictureType
import com.lonx.audiotag.model.AudioTagData
import com.lonx.audiotag.model.type

/** 有些下载器把唯一的封面标为 Other。按原文件判断，避免移除正封面后误删剩下的独立图片。 */
internal fun AudioTagData.isCover(picture: AudioPicture): Boolean =
    pictureSupport == AudioPictureSupport.CoverOnly ||
        picture.type == AudioPictureType.FrontCover ||
        (picture.type == AudioPictureType.Other && picture.description.isBlank() && pictures.singleOrNull() == picture)

internal fun AudioTagData.picturesExceptCover(draft: List<AudioPicture> = pictures): List<AudioPicture> =
    draft.filterNot(this::isCover)

class PictureMutationResolver(
    private val imageBytesFetcher: ImageBytesFetcher,
    private val mimeTypeDetector: ImageMimeTypeDetector
) {
    /** null 保持文件中的图片，空列表明确删除全部。只有单独变更封面需要合并原图。 */
    suspend fun resolve(
        update: PictureUpdate,
        readCurrent: suspend () -> AudioTagData
    ): List<AudioPicture>? {
        return when (update) {
            PictureUpdate.Unchanged -> null
            is PictureUpdate.ReplaceAll -> update.pictures
            is PictureUpdate.FrontCover -> {
                val picture = update.source.takeIf { it.isNotEmpty() }?.let { source ->
                    val bytes = imageBytesFetcher.fetch(source)?.takeIf { it.isNotEmpty() }
                        ?: throw IllegalStateException("Unable to read image source")
                    AudioPicture(
                        data = bytes,
                        mimeType = mimeTypeDetector.detect(bytes),
                        pictureType = AudioPictureType.FrontCover.tagLibName
                    )
                }
                val others = update.otherPictures ?: readCurrent().picturesExceptCover()
                if (picture == null) others else listOf(picture) + others
            }
        }
    }
}
