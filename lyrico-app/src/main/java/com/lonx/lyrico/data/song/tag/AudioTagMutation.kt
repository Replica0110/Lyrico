package com.lonx.lyrico.data.song.tag

import com.lonx.audiotag.model.AudioPicture

/** 只有变动的字段才进入写入请求。空串删除文本，零清除评分。 */
data class AudioTagMutation(
    val updates: Map<String, String> = emptyMap(),
    val rating: Int? = null,
    val pictureUpdate: PictureUpdate = PictureUpdate.Unchanged
) {
    fun isEmpty(): Boolean = updates.isEmpty() && rating == null && pictureUpdate == PictureUpdate.Unchanged
}

sealed interface PictureUpdate {
    data object Unchanged : PictureUpdate

    /** 空地址删除正封面。改过其他图片时，优先基于草稿替换，即使草稿已经清空。 */
    data class FrontCover(
        val source: String,
        val otherPictures: List<AudioPicture>? = null
    ) : PictureUpdate

    data class ReplaceAll(val pictures: List<AudioPicture>) : PictureUpdate
}
