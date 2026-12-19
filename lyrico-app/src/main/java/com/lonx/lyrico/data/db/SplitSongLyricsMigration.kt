package com.lonx.lyrico.data.db

import androidx.sqlite.db.SupportSQLiteDatabase

/** v23 → v24。Room 在升级事务中执行，歌词正文只在 SQLite 内部复制。 */
internal fun splitSongLyrics(db: SupportSQLiteDatabase) {
    db.execSQL("DROP TRIGGER IF EXISTS songs_delete_search_indexes")
    db.execSQL("ALTER TABLE songs RENAME TO songs_v23")
    db.execSQL(
        """
        CREATE TABLE songs (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            folderId INTEGER NOT NULL, mediaId INTEGER NOT NULL, source TEXT NOT NULL DEFAULT 'MEDIA_STORE',
            filePath TEXT NOT NULL, fileName TEXT NOT NULL, fileSize INTEGER NOT NULL DEFAULT 0,
            fileExtension TEXT, title TEXT, artist TEXT, albumArtist TEXT, discNumber INTEGER,
            composer TEXT, lyricist TEXT, comment TEXT, album TEXT, genre TEXT, language TEXT DEFAULT NULL,
            trackerNumber TEXT, date TEXT, copyright TEXT DEFAULT NULL, rating INTEGER DEFAULT NULL,
            replayGainTrackGain TEXT DEFAULT NULL, replayGainTrackPeak TEXT DEFAULT NULL,
            replayGainAlbumGain TEXT DEFAULT NULL, replayGainAlbumPeak TEXT DEFAULT NULL,
            replayGainReferenceLoudness TEXT DEFAULT NULL,
            durationMilliseconds INTEGER NOT NULL, bitrate INTEGER NOT NULL,
            sampleRate INTEGER NOT NULL, channels INTEGER NOT NULL,
            fileLastModified INTEGER NOT NULL, fileAdded INTEGER NOT NULL DEFAULT 0, dbUpdateTime INTEGER NOT NULL,
            titleGroupKey TEXT NOT NULL, titleSortKey TEXT NOT NULL,
            artistGroupKey TEXT NOT NULL, artistSortKey TEXT NOT NULL,
            albumGroupKey TEXT NOT NULL DEFAULT '#', albumSortKey TEXT NOT NULL DEFAULT '2_',
            uri TEXT NOT NULL DEFAULT '0',
            FOREIGN KEY(folderId) REFERENCES folders(id) ON DELETE CASCADE
        )
        """.trimIndent()
    )
    // 早期版本通过 ALTER TABLE 逐步增加字段，不能依赖原表的物理列顺序。
    val columns = """
        id, folderId, mediaId, source, filePath, fileName, fileSize, fileExtension, title, artist,
        albumArtist, discNumber, composer, lyricist, comment, album, genre, language, trackerNumber, date,
        copyright, rating, replayGainTrackGain, replayGainTrackPeak, replayGainAlbumGain,
        replayGainAlbumPeak, replayGainReferenceLoudness, durationMilliseconds, bitrate, sampleRate,
        channels, fileLastModified, fileAdded, dbUpdateTime, titleGroupKey, titleSortKey, artistGroupKey,
        artistSortKey, albumGroupKey, albumSortKey, uri
    """.trimIndent()
    db.execSQL("INSERT INTO songs ($columns) SELECT $columns FROM songs_v23")
    // 已删除的最高 ID 不会出现在复制的行里，仍要保留自增序号。
    db.execSQL(
        """
        UPDATE sqlite_sequence SET seq = MAX(seq, COALESCE(
            (SELECT seq FROM sqlite_sequence WHERE name = 'songs_v23'), 0
        )) WHERE name = 'songs'
        """.trimIndent()
    )
    db.execSQL(
        """
        CREATE TABLE song_lyrics (
            songId INTEGER NOT NULL PRIMARY KEY, lyrics TEXT, lyricSearchText TEXT,
            FOREIGN KEY(songId) REFERENCES songs(id) ON DELETE CASCADE
        )
        """.trimIndent()
    )
    db.execSQL(
        """
        INSERT INTO song_lyrics (songId, lyrics, lyricSearchText)
        SELECT id, lyrics, lyricSearchText FROM songs_v23
        WHERE lyrics IS NOT NULL OR lyricSearchText IS NOT NULL
        """.trimIndent()
    )

    // SQLite 各版本对重命名时外键目标的处理不同，显式将两张关联表指回新 songs。
    migrateSongRefs(db, "artist_song", "artistId", "artists")
    migrateSongRefs(db, "album_song", "albumId", "albums")
    db.execSQL("DROP TABLE songs_v23")
    db.execSQL("CREATE UNIQUE INDEX index_songs_uri ON songs(uri)")
    db.execSQL("CREATE INDEX index_songs_filePath ON songs(filePath)")
    db.execSQL("CREATE INDEX index_songs_folderId ON songs(folderId)")
    db.execSQL("CREATE INDEX index_songs_titleGroupKey_titleSortKey ON songs(titleGroupKey, titleSortKey)")
    db.execSQL("CREATE INDEX index_songs_artistGroupKey_artistSortKey ON songs(artistGroupKey, artistSortKey)")
    db.execSQL("CREATE INDEX index_songs_albumGroupKey_albumSortKey ON songs(albumGroupKey, albumSortKey)")
    db.execSQL("CREATE INDEX index_songs_fileLastModified ON songs(fileLastModified)")
    db.execSQL("CREATE INDEX index_songs_fileAdded ON songs(fileAdded)")
}

private fun migrateSongRefs(db: SupportSQLiteDatabase, table: String, key: String, parent: String) {
    val old = "${table}_v23"
    db.execSQL("ALTER TABLE $table RENAME TO $old")
    db.execSQL(
        """
        CREATE TABLE $table (
            $key INTEGER NOT NULL, songId INTEGER NOT NULL,
            PRIMARY KEY($key, songId),
            FOREIGN KEY($key) REFERENCES $parent(id) ON DELETE CASCADE,
            FOREIGN KEY(songId) REFERENCES songs(id) ON DELETE CASCADE
        )
        """.trimIndent()
    )
    db.execSQL("INSERT INTO $table ($key, songId) SELECT $key, songId FROM $old")
    db.execSQL("DROP TABLE $old")
    db.execSQL("CREATE INDEX index_${table}_$key ON $table($key)")
    db.execSQL("CREATE INDEX index_${table}_songId ON $table(songId)")
}
