package com.lonx.lyrico.data.settings.backup

import androidx.datastore.preferences.core.Preferences
import com.lonx.lyrico.data.settings.LegacySettings
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

private const val MANIFEST = "manifest.json"
private const val MAX_BYTES = 8 * 1024 * 1024
private val fileName = Regex("[A-Za-z][A-Za-z0-9]*[.]json")

@Serializable
private data class BackupManifest(val format: String, val version: Int, val files: List<String>)

internal fun Json.encodeSettingsFile(settings: SettingsBackup): ByteArray {
    val fields = encodeToJsonElement(settings).jsonObject.filterValues { it !is JsonNull }
    // 以功能分组，文件内省略 DataStore 路径的组名前缀。
    val files = fields.entries
        .groupBy { it.key.substringBefore('.') + ".json" }
        .mapValues { (_, entries) -> JsonObject(entries.associate { it.key.substringAfter('.') to it.value }) }
    val output = ByteArrayOutputStream()
    ZipOutputStream(output).use { zip ->
        var remaining = MAX_BYTES
        fun write(name: String, text: String) {
            val bytes = text.encodeToByteArray()
            remaining -= bytes.size
            require(remaining >= 0)
            zip.putNextEntry(ZipEntry(name))
            zip.write(bytes)
            zip.closeEntry()
        }
        write(MANIFEST, encodeToString(BackupManifest("lyrico-backup", 2, files.keys.toList())))
        for ((name, data) in files) write(name, encodeToString(data))
    }
    return output.toByteArray()
}

// 不向文件系统解压，限制全部条目的解压总量，清单和所有分组校验完成后才允许写入设置。
internal fun Json.decodeSettingsFile(input: InputStream, prefs: Preferences): SettingsBackup {
    val stream = input.buffered()
    stream.mark(2)
    val archive = stream.read() == 'P'.code && stream.read() == 'K'.code
    stream.reset()
    val backup = if (archive) {
        readArchive(stream)
    } else {
        val text = stream.readLimited(MAX_BYTES).decodeToString(throwOnInvalidSequence = true)
        LegacySettings.readBackup(parseToJsonElement(text.removePrefix("\uFEFF")).jsonObject, prefs)
    }
    backup.validate()
    return backup
}

private fun Json.readArchive(stream: InputStream): SettingsBackup {
    val files = mutableMapOf<String, JsonObject>()
    ZipInputStream(stream).use { zip ->
        var remaining = MAX_BYTES
        while (true) {
            val name = zip.nextEntry?.name ?: break
            require(files.size < 64 && name !in files && fileName.matches(name))
            val bytes = zip.readLimited(remaining)
            remaining -= bytes.size
            files[name] = parseToJsonElement(bytes.decodeToString(throwOnInvalidSequence = true)).jsonObject
        }
    }
    val manifest = decodeFromJsonElement<BackupManifest>(requireNotNull(files.remove(MANIFEST)))
    require(manifest.version == 2 && manifest.format == "lyrico-backup")
    require(files.isNotEmpty() && files.keys == manifest.files.toSet() && files.size == manifest.files.size)
    val fields = mutableMapOf<String, JsonElement>()
    for ((name, data) in files) {
        val group = name.removeSuffix(".json")
        for ((key, value) in data) {
            if ('.' !in key) fields["$group.$key"] = value
        }
    }
    val backup = decodeFromJsonElement<SettingsBackup>(JsonObject(fields))
    require(backup != SettingsBackup())
    return backup
}

private fun InputStream.readLimited(limit: Int): ByteArray {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    val output = ByteArrayOutputStream()
    while (true) {
        val count = read(buffer)
        if (count < 0) return output.toByteArray()
        require(output.size() + count <= limit)
        output.write(buffer, 0, count)
    }
}
