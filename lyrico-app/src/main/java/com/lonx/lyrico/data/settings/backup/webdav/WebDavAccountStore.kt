package com.lonx.lyrico.data.settings.backup.webdav

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val KEY_ALIAS = "lyrico.webdav"
private const val PROVIDER = "AndroidKeyStore"
internal const val DEFAULT_BACKUP_PATH = "Lyrico"

@Serializable
internal class WebDavAccount(
    @SerialName("directory") val serverUrl: String,
    val path: String = DEFAULT_BACKUP_PATH,
    val user: String,
    val password: String,
)

// 账号仅在本机加密保存，不随应用设置导出。
internal class WebDavAccountStore(context: Context) {
    private val file = AtomicFile(File(context.noBackupFilesDir, "webdav.bin"))

    private fun key(): SecretKey {
        val store = KeyStore.getInstance(PROVIDER).apply { load(null) }
        return store.getKey(KEY_ALIAS, null) as? SecretKey ?: KeyGenerator.getInstance("AES", PROVIDER).run {
            init(
                KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
            )
            generateKey()
        }
    }

    fun read(): WebDavAccount? {
        val bytes = try {
            file.readFully()
        } catch (_: java.io.FileNotFoundException) {
            return null
        }
        require(bytes.size >= 28)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes, 0, 12))
        return Json.decodeFromString<WebDavAccount>(cipher.doFinal(bytes, 12, bytes.size - 12).decodeToString())
    }

    fun save(account: WebDavAccount) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val data = cipher.iv + cipher.doFinal(Json.encodeToString(account).encodeToByteArray())
        val stream = file.startWrite()
        try {
            stream.write(data)
            file.finishWrite(stream)
        } catch (e: Exception) {
            file.failWrite(stream)
            throw e
        }
    }

    fun clear() {
        file.delete()
        KeyStore.getInstance(PROVIDER).apply { load(null) }.deleteEntry(KEY_ALIAS)
    }
}
