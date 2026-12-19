package com.lonx.lyrico.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/** 使用曲库 ID 关联，重命名或 URI 变化时无需重写歌词。 */
@Entity(
    tableName = "song_lyrics",
    foreignKeys = [
        ForeignKey(
            entity = SongEntity::class,
            parentColumns = ["id"],
            childColumns = ["songId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class SongLyricsEntity(
    @PrimaryKey val songId: Long,
    val lyrics: String?,
    // null 表示尚未索引，空串表示已处理但没有可搜索的行。
    val lyricSearchText: String?
)
