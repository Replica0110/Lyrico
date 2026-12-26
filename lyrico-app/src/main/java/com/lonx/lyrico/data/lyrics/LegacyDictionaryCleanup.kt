package com.lonx.lyrico.data.lyrics

import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS

/** Retire only copies created by the old importer. Never resolve paths from a pointer file. */
internal fun cleanLegacyDictionaries(noBackupFilesDir: File) {
    val directory = File(noBackupFilesDir, "phonetics")
    if (!Files.isDirectory(directory.toPath(), NOFOLLOW_LINKS)) return

    val dictionary = Regex("""[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}\.lpd""")
    for (file in directory.listFiles() ?: return) {
        val name = file.name
        val imported = name == "JAPANESE.active" || name == "CANTONESE.active" ||
                dictionary.matches(name) || (name.startsWith("download-") && name.endsWith(".tmp"))
        if (imported && Files.isRegularFile(file.toPath(), NOFOLLOW_LINKS)) file.delete()
    }
    // Only an empty directory is removed. Leftovers can be retried on the next launch.
    directory.delete()
}
