package com.lonx.lyrico.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.lonx.lyrico.data.db.entity.SongCustomTagKeyEntity
import kotlinx.coroutines.flow.Flow
import java.util.Locale

@Dao
interface SongCustomTagKeyDao {

    @Query(
        """
        SELECT `key`, COUNT(*) AS songCount
        FROM song_custom_tag_keys
        GROUP BY `key`
        ORDER BY songCount DESC, `key` COLLATE NOCASE ASC
        """
    )
    fun observeCustomTagKeyCounts(): Flow<List<CustomTagKeyCount>>

    @Query(
        """
        SELECT songUri
        FROM song_custom_tag_keys
        WHERE `key` = :key
        ORDER BY songUri ASC
        """
    )
    suspend fun getSongUrisByKey(key: String): List<String>

    @Query("SELECT songUri FROM song_custom_tag_keys WHERE `key` = :key ORDER BY songUri ASC")
    fun observeSongUrisByKey(key: String): Flow<List<String>>

    @Query("DELETE FROM song_custom_tag_keys WHERE songUri IN (:uris)")
    suspend fun deleteForSongs(uris: List<String>)

    @Query("UPDATE song_custom_tag_keys SET songUri = :newUri WHERE songUri = :oldUri")
    suspend fun updateSongUri(oldUri: String, newUri: String)

    @Query("DELETE FROM song_custom_tag_keys")
    suspend fun clearAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<SongCustomTagKeyEntity>)

    suspend fun replaceForSong(songUri: String, keys: List<String>) =
        replaceForSongs(mapOf(songUri to keys))

    @Transaction
    suspend fun replaceForSongs(keysByUri: Map<String, List<String>>) {
        if (keysByUri.isEmpty()) return
        deleteForSongs(keysByUri.keys.toList())
        val items = keysByUri.flatMap { (uri, keys) ->
            keys.map { it.trim().uppercase(Locale.ROOT) }
                .filter { it.isNotBlank() }
                .distinct()
                .map { SongCustomTagKeyEntity(songUri = uri, key = it) }
        }
        if (items.isNotEmpty()) {
            insertAll(items)
        }
    }
}
