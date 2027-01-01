package com.lonx.lyrico.ui.screens.settings.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.settings.backup.webdav.DEFAULT_BACKUP_PATH
import com.lonx.lyrico.data.settings.backup.webdav.WebDavAccount
import com.lonx.lyrico.data.settings.backup.webdav.WebDavAccountStore
import com.lonx.lyrico.data.settings.backup.webdav.WebDavClient
import com.lonx.lyrico.data.settings.backup.webdav.WebDavException
import com.lonx.lyrico.data.settings.backup.webdav.WebDavIssue
import com.lonx.lyrico.ui.components.message.MessageKind
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class WebDavStatus(
    val serverUrl: String = "",
    val path: String = DEFAULT_BACKUP_PATH,
    val user: String = "",
    val busy: Boolean = false,
    val storageError: Boolean = false,
) {
    fun matchesAccount(url: String, username: String): Boolean =
        serverUrl.isNotEmpty() && url == serverUrl && username == user
}

internal sealed interface BackupPrompt {
    class Overwrite(val file: ByteArray) : BackupPrompt
    class Restore(val file: ByteArray) : BackupPrompt
}

internal class BackupNotice(val text: Int, val kind: MessageKind)

internal class WebDavBackupViewModel(
    private val settings: SettingsRepository,
    private val store: WebDavAccountStore,
    private val client: WebDavClient,
) : ViewModel() {
    private var account: WebDavAccount? = null
    var status by mutableStateOf(WebDavStatus())
        private set
    var prompt by mutableStateOf<BackupPrompt?>(null)
        private set
    var notice by mutableStateOf<BackupNotice?>(null)
        private set

    init {
        submit {
            val saved = accessStore { store.read() }
            if (saved != null) setAccount(saved)
        }
    }

    private fun setAccount(value: WebDavAccount?) {
        account = value
        status = if (value == null) WebDavStatus(busy = true) else WebDavStatus(
            serverUrl = value.serverUrl, path = value.path, user = value.user, busy = true,
        )
    }

    private suspend fun <T> accessStore(block: () -> T): T = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            throw WebDavException(WebDavIssue.Storage)
        }
    }

    private fun credentials(input: WebDavAccount): WebDavAccount {
        if (input.password.isNotEmpty()) return input
        val saved = account?.takeIf { status.matchesAccount(input.serverUrl, input.user) }
            ?: throw WebDavException(WebDavIssue.Authentication)
        return WebDavAccount(saved.serverUrl, input.path, saved.user, saved.password)
    }

    suspend fun testConnection(input: WebDavAccount): WebDavIssue? {
        return try {
            val credentials = credentials(input)
            withContext(Dispatchers.IO) { client.test(credentials) }
            null
        } catch (e: Exception) {
            e.issue()
        }
    }

    fun connect(input: WebDavAccount, onConnected: () -> Unit) = submit {
        val credentials = credentials(input)
        withContext(Dispatchers.IO) { client.test(credentials) }
        accessStore { store.save(credentials) }
        setAccount(credentials)
        onConnected()
    }

    fun removeAccount() = submit {
        accessStore { store.clear() }
        setAccount(null)
    }

    fun backup() = submit(R.string.dav_backing_up) {
        val file = try {
            withContext(Dispatchers.IO) { settings.exportSettings() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            notice = BackupNotice(R.string.dav_export_error, MessageKind.Error)
            return@submit
        }
        upload(file, overwrite = false)
    }

    private suspend fun upload(file: ByteArray, overwrite: Boolean) {
        val target = requireNotNull(account)
        try {
            withContext(Dispatchers.IO) { client.upload(target, file, overwrite) }
            notice = BackupNotice(R.string.dav_backed_up, MessageKind.Success)
        } catch (e: WebDavException) {
            if (e.issue != WebDavIssue.Exists) throw e
            prompt = BackupPrompt.Overwrite(file)
        }
    }

    fun download() = submit(R.string.dav_downloading) {
        val target = requireNotNull(account)
        val file = withContext(Dispatchers.IO) { client.download(target) }
        prompt = BackupPrompt.Restore(file)
    }

    fun confirmOverwrite() {
        val pending = prompt as? BackupPrompt.Overwrite ?: return
        submit(R.string.dav_backing_up) { upload(pending.file, overwrite = true) }
    }

    fun restore() {
        val pending = prompt as? BackupPrompt.Restore ?: return
        submit(R.string.dav_restoring) {
            val restored = withContext(Dispatchers.IO) { settings.importSettings(pending.file.inputStream()) }
            if (!restored) throw WebDavException(WebDavIssue.InvalidBackup)
            notice = BackupNotice(R.string.dav_restored, MessageKind.Success)
        }
    }

    fun dismissPrompt() {
        prompt = null
    }

    fun consumeNotice(value: BackupNotice) {
        if (notice === value) notice = null
    }

    private fun submit(progress: Int? = null, action: suspend () -> Unit) {
        if (status.busy) return
        prompt = null
        status = status.copy(busy = true)
        notice = progress?.let { BackupNotice(it, MessageKind.Progress) }
        viewModelScope.launch {
            try {
                action()
            } catch (e: Exception) {
                val issue = e.issue()
                if (issue == WebDavIssue.Storage) status = status.copy(storageError = true)
                notice = BackupNotice(issue.message, MessageKind.Error)
            } finally {
                if (notice?.kind == MessageKind.Progress) notice = null
                status = status.copy(busy = false)
            }
        }
    }

    private fun Exception.issue(): WebDavIssue = when (this) {
        is CancellationException -> throw this
        is WebDavException -> issue
        is IOException -> WebDavIssue.Network
        else -> WebDavIssue.Server
    }
}

internal val WebDavIssue.message: Int
    get() = when (this) {
        WebDavIssue.Address -> R.string.dav_address_error
        WebDavIssue.Path -> R.string.dav_path_error
        WebDavIssue.Authentication -> R.string.dav_auth_error
        WebDavIssue.Directory -> R.string.dav_folder_error
        WebDavIssue.Permission -> R.string.dav_permission_error
        WebDavIssue.Network -> R.string.dav_network_error
        WebDavIssue.Server -> R.string.dav_server_error
        WebDavIssue.Storage -> R.string.dav_storage_error
        WebDavIssue.Missing -> R.string.dav_missing
        WebDavIssue.InvalidBackup -> R.string.dav_data_error
        WebDavIssue.TooLarge -> R.string.dav_size_error
        WebDavIssue.Exists -> R.string.dav_overwrite
    }
