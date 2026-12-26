package com.lonx.lyrico.data.lyrics

import android.content.Context
import android.net.Uri
import com.lonx.lyrico.phonetics.PhoneticEngine
import com.lonx.lyrico.phonetics.PhoneticLanguage
import com.lonx.lyrico.phonetics.ReadingToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.util.UUID
import java.util.zip.ZipFile
import kotlin.coroutines.coroutineContext

data class InstalledDictionary(
    val language: PhoneticLanguage,
    val version: String,
    val license: String,
    val size: Long,
    val format: String,
    val entryCount: Int,
)

fun interface LyricsReadingProvider {
    fun annotate(language: PhoneticLanguage, text: String, overrides: Map<String, String>): List<ReadingToken>
}

class PhoneticDictionaries(context: Context, private val calls: Call.Factory) : LyricsReadingProvider {
    private val resolver = context.contentResolver
    private val store by lazy { DictionaryStore(File(context.noBackupFilesDir, "phonetics")) }

    override fun annotate(language: PhoneticLanguage, text: String, overrides: Map<String, String>) =
        store.engine(language)?.annotate(text, overrides).orEmpty()

    suspend fun installed(): List<InstalledDictionary> = withContext(Dispatchers.IO) { store.installed() }

    suspend fun importFile(uri: Uri): InstalledDictionary = withContext(Dispatchers.IO) {
        requireNotNull(resolver.openInputStream(uri)).use { store.install(it) }
    }

    suspend fun download(url: String): InstalledDictionary = withContext(Dispatchers.IO) {
        val address = url.trim().toHttpUrl()
        require(address.isHttps)
        val request = Request.Builder().url(address).header("Cache-Control", "no-store").build()
        calls.newCall(request).execute().use { response ->
            check(response.isSuccessful && response.request.url.isHttps)
            store.install(response.body.byteStream())
        }
    }

    suspend fun delete(language: PhoneticLanguage) = withContext(Dispatchers.IO) { store.delete(language) }
}

/** Readers keep the old mapping until their work finishes. Never rewrite a mapped file in place. */
internal class DictionaryStore(private val directory: File) {
    private val engines = mutableMapOf<PhoneticLanguage, PhoneticEngine?>()

    // Only the small pointer is replaced. A mapped dictionary cannot be renamed on Windows.
    private fun pointer(language: PhoneticLanguage) = File(directory, "${language.name}.active")

    private fun activeFile(language: PhoneticLanguage): File? {
        val pointer = pointer(language)
        if (!pointer.isFile) return null
        val id = try {
            UUID.fromString(pointer.readText())
        } catch (_: IllegalArgumentException) {
            return null
        }
        return File(directory, "$id.lpd").takeIf { it.isFile }
    }

    init {
        // Interrupted imports and files still mapped at the last replacement are safe to reclaim.
        val active = PhoneticLanguage.entries.mapNotNull(::activeFile).toSet()
        directory.listFiles()?.forEach { file ->
            if (file.extension in setOf("tmp", "lpd") && file !in active) file.delete()
        }
    }

    @Synchronized
    fun engine(language: PhoneticLanguage): PhoneticEngine? {
        if (language in engines) return engines[language]
        val source = activeFile(language) ?: return null
        val engine = try {
            PhoneticEngine.open(source, verify = false).takeIf { it.language == language }
        } catch (_: IllegalArgumentException) {
            // Do not remap an unsupported dictionary for every lyric line. Installation replaces this entry.
            null
        }
        engines[language] = engine
        return engine
    }

    @Synchronized
    fun installed() = PhoneticLanguage.entries.mapNotNull { language ->
        // A damaged dictionary must not prevent managing the other language or reinstalling.
        try {
            activeFile(language)?.let { source -> engine(language)?.info(source) }
        } catch (_: IOException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    @Synchronized
    fun delete(language: PhoneticLanguage) {
        val previous = activeFile(language)
        Files.deleteIfExists(pointer(language).toPath())
        engines.remove(language)
        previous?.delete()
    }

    suspend fun install(input: InputStream): InstalledDictionary {
        directory.mkdirs()
        val id = UUID.randomUUID()
        val staged = File(directory, "$id.lpd")
        val incoming = File.createTempFile("download-", ".tmp", directory)
        var published = false
        try {
            input.buffered().let { stream ->
                stream.mark(1)
                val archive = stream.read() == 'P'.code
                stream.reset()
                if (archive) {
                    stream.copyDictionaryTo(incoming)
                    ZipFile(incoming).use { zip ->
                        val entry = zip.entries().asSequence().single()
                        require(!entry.isDirectory && entry.name.endsWith(".lpd", ignoreCase = true))
                        zip.getInputStream(entry).use { it.copyDictionaryTo(staged) }
                    }
                } else {
                    stream.copyDictionaryTo(staged)
                }
            }
            val engine = PhoneticEngine.open(staged)
            coroutineContext.ensureActive()
            incoming.writeText(id.toString())
            return synchronized(this) {
                val previous = activeFile(engine.language)
                Files.move(incoming.toPath(), pointer(engine.language).toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
                published = true
                engines[engine.language] = engine
                previous?.delete()
                engine.info(staged)
            }
        } finally {
            if (!published) staged.delete()
            incoming.delete()
        }
    }

    private fun PhoneticEngine.info(source: File) = InstalledDictionary(
        language = language,
        version = version,
        license = license,
        size = source.length(),
        format = format,
        entryCount = entryCount,
    )

    private suspend fun InputStream.copyDictionaryTo(target: File) {
        val buffer = ByteArray(64 * 1024)
        target.outputStream().use { output ->
            var total = 0L
            while (true) {
                coroutineContext.ensureActive()
                val count = read(buffer)
                if (count == -1) break
                total += count
                require(total <= 320L * 1024 * 1024)
                output.write(buffer, 0, count)
            }
        }
    }
}
